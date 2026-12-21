package com.jemari.workapproval.port;

import com.jemari.workapproval.dto.WorkApprovalResponse;

/**
 * Interface port untuk operasi work approval.
 * Semua method di sini diimplementasikan oleh WorkApprovalService.
 * Fallback config (WorkApprovalPortFallbackConfig) hanya dipakai untuk port
 * DeliverableApprovalPort/NotifierPort, bukan untuk port ini (service selalu tersedia).
 */
public interface WorkApprovalPort {

    /**
     * Proses persetujuan work approval untuk proyek: validasi pemilik/status/deliverable/escrow,
     * simpan WorkApproval (amountReleased = total escrow, BigDecimal), approve semua deliverable,
     * lepas pembayaran kedua via escrowService.releaseSecondPayment (escrow -> DILEPAS,
     * project -> SELESAI), lalu notifikasi freelancer (gagal notifikasi tidak membatalkan transaksi).
     *
     * @param projectId ID proyek
     * @param userId    ID user UMKM yang login dan menyetujui
     * @param note      Catatan opsional dari UMKM saat menyetujui (maks 500 karakter)
     * @return WorkApprovalResponse dengan status "SELESAI"
     * @throws org.springframework.security.access.AccessDeniedException (403) bila pemilik bukan UMKM proyek
     * @throws com.jemari.common.exception.AppException (400/409) bila validasi bisnis gagal
     */
    WorkApprovalResponse approve(Long projectId, Long userId, String note);

    /**
     * Dapatkan work approval berdasarkan projectId.
     * Hanya boleh diakses oleh UMKM pemilik proyek, freelancer proyek, atau ADMIN.
     *
     * @param projectId ID proyek
     * @param userId    ID user yang mengakses
     * @param isAdmin   true bila user memiliki role ADMIN
     * @return WorkApprovalResponse jika ditemukan
     * @throws org.springframework.security.access.AccessDeniedException (403) bila akses ditolak
     * @throws com.jemari.common.exception.ResourceNotFoundException (404) bila proyek/approval tidak ditemukan
     */
    WorkApprovalResponse getByProjectId(Long projectId, Long userId, boolean isAdmin);
}