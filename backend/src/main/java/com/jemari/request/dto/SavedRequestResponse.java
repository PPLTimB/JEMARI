package com.jemari.request.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jemari.request.RequestStatus;
import com.jemari.request.ServiceRequest;
import com.jemari.request.entity.SavedRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class SavedRequestResponse {

    private Long id;
    private Long requestId;
    private String requestTitle;
    private String requestCategory;
    private String requestDescription;
    private BigDecimal budget;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate deadline;
    private RequestStatus requestStatus;
    private String requestStatusLabel;
    private boolean available;
    private String umkmBusinessName;
    private String note;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    public SavedRequestResponse() {
    }

    public static SavedRequestResponse fromEntity(SavedRequest entity) {
        SavedRequestResponse dto = new SavedRequestResponse();
        dto.setId(entity.getId());
        dto.setNote(entity.getNote());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());

        ServiceRequest req = entity.getRequest();
        if (req != null) {
            dto.setRequestId(req.getId());
            dto.setRequestTitle(req.getTitle());
            dto.setRequestCategory(req.getCategory());
            dto.setRequestDescription(req.getDescription());
            dto.setBudget(req.getBudget());
            dto.setDeadline(req.getDeadline());
            dto.setRequestStatus(req.getStatus());
            dto.setRequestStatusLabel(resolveStatusLabel(req.getStatus()));
            dto.setAvailable(req.isActive() && req.getStatus() == RequestStatus.OPEN);
            if (req.getUmkmProfile() != null) {
                dto.setUmkmBusinessName(req.getUmkmProfile().getBusinessName());
            }
        }
        return dto;
    }

    private static String resolveStatusLabel(RequestStatus status) {
        if (status == null) return "-";
        return switch (status) {
            case OPEN -> "Dibuka";
            case IN_PROGRESS -> "Diproses";
            case COMPLETED -> "Selesai";
            case CLOSED -> "Ditutup";
        };
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRequestId() {
        return requestId;
    }

    public void setRequestId(Long requestId) {
        this.requestId = requestId;
    }

    public String getRequestTitle() {
        return requestTitle;
    }

    public void setRequestTitle(String requestTitle) {
        this.requestTitle = requestTitle;
    }

    public String getRequestCategory() {
        return requestCategory;
    }

    public void setRequestCategory(String requestCategory) {
        this.requestCategory = requestCategory;
    }

    public String getRequestDescription() {
        return requestDescription;
    }

    public void setRequestDescription(String requestDescription) {
        this.requestDescription = requestDescription;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public void setBudget(BigDecimal budget) {
        this.budget = budget;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public RequestStatus getRequestStatus() {
        return requestStatus;
    }

    public void setRequestStatus(RequestStatus requestStatus) {
        this.requestStatus = requestStatus;
    }

    public String getRequestStatusLabel() {
        return requestStatusLabel;
    }

    public void setRequestStatusLabel(String requestStatusLabel) {
        this.requestStatusLabel = requestStatusLabel;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public String getUmkmBusinessName() {
        return umkmBusinessName;
    }

    public void setUmkmBusinessName(String umkmBusinessName) {
        this.umkmBusinessName = umkmBusinessName;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
