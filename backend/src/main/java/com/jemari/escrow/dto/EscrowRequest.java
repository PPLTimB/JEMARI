package com.jemari.escrow.dto;

import jakarta.validation.constraints.NotNull;

public class EscrowRequest {

    @NotNull(message = "projectId wajib diisi")
    private Long projectId;

    public EscrowRequest() {
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }
}