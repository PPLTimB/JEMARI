package com.jemari.revision.gateway;

/**
 * Gerbang integrasi ke {@code NotificationService} (milik Clavin, PBI-25).
 * Menjadi satu-satunya pintu bagi modul PBI-15 untuk mengirim notifikasi ke freelancer.
 */
public interface NotificationGateway {

    /**
     * Mengirim notifikasi kepada freelancer bahwa UMKM mengajukan permintaan revisi.
     *
     * @param freelancerUserId  ID user freelancer penerima notifikasi
     * @param orderId           ID pesanan terkait
     * @param revisionRequestId ID permintaan revisi yang baru dibuat
     */
    void notifyRevisionSubmitted(Long freelancerUserId, Long orderId, Long revisionRequestId);
}
