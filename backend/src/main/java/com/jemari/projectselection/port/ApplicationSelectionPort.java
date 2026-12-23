package com.jemari.projectselection.port;

/**
 * Port untuk operasi seleksi pelamar (PBI-23 / JRI-36).
 * Implementasi nyata akan dihubungkan ke modul application setelah desain bersama
 * Ignatius/Clavin selesai. Selama belum ada adapter, fallback config menyediakan
 * implementasi yang melempar AppException (503).
 */
public interface ApplicationSelectionPort {

    /**
     * Cari lamaran berdasarkan ID.
     *
     * @param applicationId ID lamaran
     * @return snapshot lamaran, atau null jika tidak ditemukan
     */
    ApplicationSnapshot findById(Long applicationId);

    /**
     * Terima satu lamaran dan tolak sisanya untuk request yang sama.
     *
     * @param requestId         ID request
     * @param acceptedApplicationId ID lamaran yang diterima
     */
    void acceptAndRejectOthers(Long requestId, Long acceptedApplicationId);
}