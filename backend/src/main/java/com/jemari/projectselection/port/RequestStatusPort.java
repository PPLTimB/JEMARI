package com.jemari.projectselection.port;

/**
 * Port untuk operasi status request (PBI-23 / JRI-36).
 * Implementasi nyata akan dihubungkan ke modul request setelah desain selesai.
 */
public interface RequestStatusPort {

    /**
     * Cari request berdasarkan ID.
     *
     * @param requestId ID request
     * @return snapshot request, atau null jika tidak ditemukan
     */
    RequestSnapshot findById(Long requestId);

    /**
     * Tandai request sebagai IN_PROGRESS.
     *
     * @param requestId ID request
     */
    void markInProgress(Long requestId);
}