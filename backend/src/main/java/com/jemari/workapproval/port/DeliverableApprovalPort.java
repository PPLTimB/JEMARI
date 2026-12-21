package com.jemari.workapproval.port;

/**
 * Port untuk menyetujui seluruh deliverable (work result file) sebuah proyek.
 * <p>Implementasi nyata dihubungkan ke WorkResultFileService setelah PBI Steven selesai.
 * Selama belum ada adapter nyata, WorkApprovalPortFallbackConfig menyediakan fallback
 * no-op + log WARN (kebijakan: jangan gagalkan seluruh alasan approval hanya karena
 * deliverable belum disetujui di level file).
 *
 * TODO: minta Steven approveAllByProject.
 */
public interface DeliverableApprovalPort {

    /**
     * Setujui semua deliverable/kerja pada sebuah proyek.
     *
     * @param projectId ID proyek
     */
    void approveAll(Long projectId);
}