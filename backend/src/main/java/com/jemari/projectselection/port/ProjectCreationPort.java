package com.jemari.projectselection.port;

/**
 * Port untuk pembuatan proyek dari lamaran (PBI-23 / JRI-36).
 * Implementasi nyata akan dihubungkan ke modul project setelah desain bersama
 * Ignatius/Clavin selesai.
 */
public interface ProjectCreationPort {

    /**
     * Buat proyek baru dari lamaran yang telah diterima.
     *
     * @param applicationId ID lamaran yang menjadi dasar proyek
     * @param notes         Catatan opsional dari UMKM
     * @return ID proyek yang baru dibuat
     */
    Long createFromApplication(Long applicationId, String notes);
}