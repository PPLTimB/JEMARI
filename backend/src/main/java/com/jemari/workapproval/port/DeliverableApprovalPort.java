package com.jemari.workapproval.port;

/**
 * Port untuk menyetujui seluruh deliverable (work result file) sebuah proyek.
 * Implementasi aplikasi meneruskan persetujuan ke WorkResultFileService.
 */
public interface DeliverableApprovalPort {

    /**
     * Setujui semua deliverable/kerja pada sebuah proyek.
     *
     * @param projectId ID proyek
     */
    void approveAll(Long projectId);
}