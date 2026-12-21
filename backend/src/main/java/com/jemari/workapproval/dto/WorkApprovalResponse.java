package com.jemari.workapproval.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Response DTO untuk endpoint work approval.
 * Berisi data ringkas yang dikirim ke frontend.
 * amountReleased WAJIB BigDecimal (uang), approvedAt dalam LocalDateTime.
 */
public class WorkApprovalResponse {

    private Long projectId;
    private String status;
    private LocalDateTime approvedAt;
    private BigDecimal amountReleased;

    // Constructor dari entity/work approval service
    public WorkApprovalResponse(Long projectId, String status, LocalDateTime approvedAt, BigDecimal amountReleased) {
        this.projectId = projectId;
        this.status = status;
        this.approvedAt = approvedAt;
        this.amountReleased = amountReleased;
    }

    // Default constructor
    public WorkApprovalResponse() {
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public BigDecimal getAmountReleased() {
        return amountReleased;
    }

    public void setAmountReleased(BigDecimal amountReleased) {
        this.amountReleased = amountReleased;
    }
}