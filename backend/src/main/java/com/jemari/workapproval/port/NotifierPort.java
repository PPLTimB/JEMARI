package com.jemari.workapproval.port;

/**
 * Port untuk mengirim notifikasi ke user (freelancer/UMKM).
 * Implementasi nyata bisa ke email, SMS, atau notifikasi in-app.
 * Interface ini hanya definisi method; fallback akan melempar AppException jika belum ada adapter.
 *
 * Catatan: Method ini sedang disepakati dengan Clavin (bersama-sama).
 * "Menunggu kesepakatan dengan Clavin".
 */
public interface NotifierPort {

    /**
     * Kirim notifikasi ke user.
     *
     * @param userId ID user yang akan menerima notifikasi
     * @param type   Jenis notifikasi (contoh: "WORK_APPROVAL_SUCCESS", "PAYMENT_RELEASED")
     * @param refId  ID referensi (misalnya projectId)
     */
    void notify(Long userId, String type, Long refId);
}