package com.jemari.revision.gateway;

import java.util.Optional;

/**
 * Gerbang integrasi ke modul pesanan/proyek (milik Arsya, PBI-13/PBI-23)
 * serta status pengiriman hasil kerja (milik Steven, PBI-20).
 */
public interface OrderGateway {

    /**
     * Mengambil informasi ringkas pesanan berdasarkan ID pesanan.
     *
     * @param orderId ID pesanan
     * @return informasi pesanan jika ditemukan, atau kosong jika tidak ada
     */
    Optional<OrderSnapshot> getOrder(Long orderId);

    /**
     * Mengubah status pesanan menjadi "revisi" setelah permintaan revisi tercatat.
     *
     * @param orderId ID pesanan
     */
    void markOrderInRevision(Long orderId);

    /**
     * Memeriksa apakah status pesanan saat ini menandakan hasil kerja sudah dikirim
     * oleh freelancer dan sedang menunggu persetujuan UMKM.
     *
     * @param orderStatus status pesanan dari modul pesanan
     * @return true jika status pesanan adalah "menunggu persetujuan"
     */
    default boolean isAwaitingApproval(String orderStatus) {
        if (orderStatus == null) {
            return false;
        }
        String normalized = orderStatus.trim()
                .toUpperCase()
                .replace('-', '_')
                .replace(' ', '_');
        return "MENUNGGU_PERSETUJUAN".equals(normalized)
                || "WAITING_APPROVAL".equals(normalized)
                || "PENDING_APPROVAL".equals(normalized);
    }

    /**
     * Ringkasan data pesanan yang dibutuhkan oleh modul pengajuan revisi.
     *
     * @param orderId          ID pesanan
     * @param umkmUserId       ID user UMKM pemilik pesanan
     * @param freelancerUserId ID user freelancer pelaksana pesanan (untuk tujuan notifikasi)
     * @param status           status pesanan saat ini
     */
    record OrderSnapshot(
            Long orderId,
            Long umkmUserId,
            Long freelancerUserId,
            String status
    ) {
    }
}
