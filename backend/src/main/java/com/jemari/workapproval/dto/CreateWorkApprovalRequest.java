package com.jemari.workapproval.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request DTO untuk membuat work approval (POST /api/work-approvals).
 * Validasi: projectId wajib, note opsional maks 500 karakter.
 */
public class CreateWorkApprovalRequest {

    @NotNull(message = "projectId wajib diisi")
    private Long projectId;

    @Size(max = 500, message = "note maksimal 500 karakter")
    private String note;

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}