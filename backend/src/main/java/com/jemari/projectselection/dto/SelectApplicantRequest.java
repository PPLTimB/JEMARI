package com.jemari.projectselection.dto;

import jakarta.validation.constraints.NotNull;

public class SelectApplicantRequest {

    @NotNull(message = "applicationId wajib diisi")
    private Long applicationId;

    private String notes;

    public SelectApplicantRequest() {
    }

    public SelectApplicantRequest(Long applicationId, String notes) {
        this.applicationId = applicationId;
        this.notes = notes;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}