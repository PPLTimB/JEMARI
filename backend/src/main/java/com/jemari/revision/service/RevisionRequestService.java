package com.jemari.revision.service;

import com.jemari.common.dto.ErrorDetail;
import com.jemari.common.exception.AppException;
import com.jemari.common.exception.ResourceNotFoundException;
import com.jemari.revision.dto.CreateRevisionRequest;
import com.jemari.revision.dto.RevisionRequestResponse;
import com.jemari.revision.dto.RevisionStatusResponse;
import com.jemari.revision.dto.UpdateRevisionRequest;
import com.jemari.revision.entity.RevisionRequest;
import com.jemari.revision.entity.RevisionRequestStatus;
import com.jemari.revision.gateway.NotificationGateway;
import com.jemari.revision.gateway.OrderGateway;
import com.jemari.revision.gateway.OrderGateway.OrderSnapshot;
import com.jemari.revision.gateway.RevisionQuotaGateway;
import com.jemari.revision.repository.RevisionRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service pengelola pengajuan, pembacaan, pembaruan, dan penarikan permintaan revisi oleh UMKM (PBI-15, UC-14).
 */
@Service
public class RevisionRequestService {

    private static final int MAX_NOTES_LENGTH = 1000;

    /**
     * Kebijakan pengembalian kuota revisi saat permintaan revisi ditarik (WITHDRAWN).
     * Diisolasikan di satu konstanta/method agar mudah disesuaikan setelah konfirmasi ke PM.
     */
    static final boolean RESTORE_QUOTA_ON_WITHDRAW = true;

    private final RevisionRequestRepository revisionRequestRepository;
    private final OrderGateway orderGateway;
    private final RevisionQuotaGateway revisionQuotaGateway;
    private final NotificationGateway notificationGateway;

    public RevisionRequestService(
            RevisionRequestRepository revisionRequestRepository,
            OrderGateway orderGateway,
            RevisionQuotaGateway revisionQuotaGateway,
            NotificationGateway notificationGateway) {
        this.revisionRequestRepository = revisionRequestRepository;
        this.orderGateway = orderGateway;
        this.revisionQuotaGateway = revisionQuotaGateway;
        this.notificationGateway = notificationGateway;
    }

    /**
     * Memeriksa kelayakan pengajuan revisi dan sisa kuota untuk suatu pesanan milik UMKM.
     */
    @Transactional(readOnly = true)
    public RevisionStatusResponse getRevisionStatus(Long orderId, Long umkmUserId) {
        OrderSnapshot order = validateOrderOwnership(orderId, umkmUserId);
        int remainingQuota = revisionQuotaGateway.getRemainingQuota(orderId);

        if (!orderGateway.isAwaitingApproval(order.status())) {
            return new RevisionStatusResponse(
                    orderId,
                    false,
                    remainingQuota,
                    order.status(),
                    "Revisi tidak dapat diajukan karena hasil kerja belum dikirim atau status pesanan bukan menunggu persetujuan"
            );
        }

        if (remainingQuota <= 0) {
            return new RevisionStatusResponse(
                    orderId,
                    false,
                    0,
                    order.status(),
                    "Kuota revisi untuk pesanan ini sudah habis"
            );
        }

        return new RevisionStatusResponse(
                orderId,
                true,
                remainingQuota,
                order.status(),
                null
        );
    }

    /**
     * Mengajukan permintaan revisi baru oleh UMKM sesuai urutan validasi UC-14.
     *
     * <p>Seluruh langkah dijalankan dalam satu transaksi database lokal: bila langkah
     * pengurangan kuota, perubahan status pesanan, atau pengiriman notifikasi gagal,
     * penyimpanan ke tabel {@code revision_requests} otomatis di-rollback agar tidak
     * meninggalkan data setengah jadi.
     */
    @Transactional
    public RevisionRequestResponse createRevision(Long orderId, Long umkmUserId, CreateRevisionRequest request) {
        // 1. Pesanan harus ada dan dimiliki oleh UMKM yang login
        OrderSnapshot order = validateOrderOwnership(orderId, umkmUserId);

        // 2. Hasil kerja harus sudah dikirim (status pesanan "menunggu persetujuan")
        if (!orderGateway.isAwaitingApproval(order.status())) {
            throw new AppException(
                    "Revisi hanya dapat diajukan ketika hasil kerja sudah dikirim dan menunggu persetujuan",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("status", "Status pesanan saat ini bukan menunggu persetujuan"))
            );
        }

        // 3. Kuota revisi harus masih tersisa
        int remainingQuota = revisionQuotaGateway.getRemainingQuota(orderId);
        if (remainingQuota <= 0) {
            throw new AppException(
                    "Kuota revisi untuk pesanan ini sudah habis",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("quota", "Kuota revisi sudah habis"))
            );
        }

        // 4. Catatan revisi tidak boleh kosong dan maksimal 1000 karakter
        String sanitizedNotes = validateAndNormalizeNotes(request != null ? request.notes() : null);

        // 5. Simpan permintaan revisi, kurangi kuota, ubah status pesanan, dan beri tahu freelancer
        RevisionRequest revision = new RevisionRequest(orderId, umkmUserId, sanitizedNotes);
        RevisionRequest saved = revisionRequestRepository.save(revision);

        revisionQuotaGateway.consumeQuota(orderId);
        orderGateway.markOrderInRevision(orderId);
        notificationGateway.notifyRevisionSubmitted(order.freelancerUserId(), orderId, saved.getId());

        return RevisionRequestResponse.fromEntity(saved);
    }

    /**
     * Mengambil daftar seluruh permintaan revisi pada suatu pesanan milik UMKM.
     */
    @Transactional(readOnly = true)
    public List<RevisionRequestResponse> getRevisionsByOrder(Long orderId, Long umkmUserId) {
        validateOrderOwnership(orderId, umkmUserId);

        return revisionRequestRepository.findByOrderIdOrderByCreatedAtDesc(orderId)
                .stream()
                .map(RevisionRequestResponse::fromEntity)
                .toList();
    }

    /**
     * Mengambil detail satu permintaan revisi milik UMKM yang login.
     */
    @Transactional(readOnly = true)
    public RevisionRequestResponse getRevisionById(Long revisionId, Long umkmUserId) {
        RevisionRequest revision = getOwnedRevision(revisionId, umkmUserId);
        return RevisionRequestResponse.fromEntity(revision);
    }

    /**
     * Memperbarui catatan permintaan revisi milik UMKM selama status masih SUBMITTED.
     */
    @Transactional
    public RevisionRequestResponse updateRevision(Long revisionId, Long umkmUserId, UpdateRevisionRequest request) {
        RevisionRequest revision = getOwnedRevision(revisionId, umkmUserId);

        if (revision.getStatus() != RevisionRequestStatus.SUBMITTED) {
            throw new AppException(
                    "Permintaan revisi hanya dapat diubah selama berstatus SUBMITTED",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("status", "Permintaan revisi yang sudah ditarik tidak dapat diubah"))
            );
        }

        String sanitizedNotes = validateAndNormalizeNotes(request != null ? request.notes() : null);
        revision.setNotes(sanitizedNotes);

        RevisionRequest updated = revisionRequestRepository.save(revision);
        return RevisionRequestResponse.fromEntity(updated);
    }

    /**
     * Menarik permintaan revisi milik UMKM dengan mengubah status menjadi WITHDRAWN (tanpa menghapus baris).
     */
    @Transactional
    public RevisionRequestResponse withdrawRevision(Long revisionId, Long umkmUserId) {
        RevisionRequest revision = getOwnedRevision(revisionId, umkmUserId);

        if (revision.getStatus() != RevisionRequestStatus.SUBMITTED) {
            throw new AppException(
                    "Permintaan revisi sudah ditarik sebelumnya",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("status", "Hanya permintaan berstatus SUBMITTED yang dapat ditarik"))
            );
        }

        revision.setStatus(RevisionRequestStatus.WITHDRAWN);
        revision.setWithdrawnAt(LocalDateTime.now());
        RevisionRequest saved = revisionRequestRepository.save(revision);

        handleQuotaOnWithdraw(revision.getOrderId());

        return RevisionRequestResponse.fromEntity(saved);
    }

    /**
     * Menangani kebijakan pengembalian kuota saat revisi ditarik.
     * Diisolasikan dalam satu method agar mudah diubah sesuai keputusan PM.
     */
    protected void handleQuotaOnWithdraw(Long orderId) {
        if (RESTORE_QUOTA_ON_WITHDRAW) {
            revisionQuotaGateway.restoreQuota(orderId);
        }
    }

    private OrderSnapshot validateOrderOwnership(Long orderId, Long umkmUserId) {
        OrderSnapshot order = orderGateway.getOrder(orderId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pesanan dengan ID " + orderId + " tidak ditemukan"
                ));

        if (order.umkmUserId() == null || !order.umkmUserId().equals(umkmUserId)) {
            throw new AppException(
                    "Anda tidak memiliki akses terhadap pesanan ini",
                    HttpStatus.FORBIDDEN
            );
        }

        return order;
    }

    private RevisionRequest getOwnedRevision(Long revisionId, Long umkmUserId) {
        RevisionRequest revision = revisionRequestRepository.findById(revisionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Permintaan revisi dengan ID " + revisionId + " tidak ditemukan"
                ));

        if (!revision.getRequesterUserId().equals(umkmUserId)) {
            throw new AppException(
                    "Anda tidak memiliki akses terhadap permintaan revisi ini",
                    HttpStatus.FORBIDDEN
            );
        }

        return revision;
    }

    private String validateAndNormalizeNotes(String rawNotes) {
        if (rawNotes == null || rawNotes.trim().isEmpty()) {
            throw new AppException(
                    "Validasi input gagal",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("notes", "Catatan revisi wajib diisi"))
            );
        }

        String trimmed = rawNotes.trim();
        if (trimmed.length() > MAX_NOTES_LENGTH) {
            throw new AppException(
                    "Validasi input gagal",
                    HttpStatus.BAD_REQUEST,
                    List.of(new ErrorDetail("notes", "Catatan revisi maksimal 1000 karakter"))
            );
        }

        return trimmed;
    }
}
