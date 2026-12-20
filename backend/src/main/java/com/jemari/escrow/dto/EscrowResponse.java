package com.jemari.escrow.dto;

import com.jemari.escrow.EscrowStatus;
import com.jemari.escrow.EscrowTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class EscrowResponse {

    private Long id;
    private Long projectId;
    private String servicePackageTitle;
    private BigDecimal totalAmount;
    private BigDecimal dpAmount;
    private EscrowStatus status;
    private LocalDateTime paidAt;
    private LocalDateTime releasedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EscrowResponse() {
    }

    public static EscrowResponse fromEntity(EscrowTransaction escrow) {
        EscrowResponse response = new EscrowResponse();
        response.setId(escrow.getId());

        if (escrow.getProject() != null) {
            response.setProjectId(escrow.getProject().getId());
            if (escrow.getProject().getServicePackage() != null) {
                response.setServicePackageTitle(escrow.getProject().getServicePackage().getTitle());
            }
        }

        response.setTotalAmount(escrow.getTotalAmount());
        response.setDpAmount(escrow.getDpAmount());
        response.setStatus(escrow.getStatus());
        response.setPaidAt(escrow.getPaidAt());
        response.setReleasedAt(escrow.getReleasedAt());
        response.setCreatedAt(escrow.getCreatedAt());
        response.setUpdatedAt(escrow.getUpdatedAt());
        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getServicePackageTitle() {
        return servicePackageTitle;
    }

    public void setServicePackageTitle(String servicePackageTitle) {
        this.servicePackageTitle = servicePackageTitle;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public BigDecimal getDpAmount() {
        return dpAmount;
    }

    public void setDpAmount(BigDecimal dpAmount) {
        this.dpAmount = dpAmount;
    }

    public EscrowStatus getStatus() {
        return status;
    }

    public void setStatus(EscrowStatus status) {
        this.status = status;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public LocalDateTime getReleasedAt() {
        return releasedAt;
    }

    public void setReleasedAt(LocalDateTime releasedAt) {
        this.releasedAt = releasedAt;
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