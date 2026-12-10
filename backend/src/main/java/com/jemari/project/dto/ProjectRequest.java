package com.jemari.project.dto;

import jakarta.validation.constraints.NotNull;

public class ProjectRequest {

    @NotNull(message = "servicePackageId wajib diisi")
    private Long servicePackageId;

    private String notes;

    public ProjectRequest() {
    }

    public Long getServicePackageId() {
        return servicePackageId;
    }

    public void setServicePackageId(Long servicePackageId) {
        this.servicePackageId = servicePackageId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
