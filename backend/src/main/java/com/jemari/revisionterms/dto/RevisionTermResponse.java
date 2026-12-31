package com.jemari.revisionterms.dto;

import java.time.LocalDateTime;

import com.jemari.revisionterms.entity.RevisionTerm;

public class RevisionTermResponse {

    private Long id;
    private Long servicePackageId;
    private Integer revisionQuota;
    private Integer revisionDeadlineDays;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public RevisionTermResponse() {
    }

    public static RevisionTermResponse fromEntity(RevisionTerm entity) {
        RevisionTermResponse response = new RevisionTermResponse();

        response.setId(entity.getId());
        response.setServicePackageId(entity.getServicePackageId());
        response.setRevisionQuota(entity.getRevisionQuota());
        response.setRevisionDeadlineDays(entity.getRevisionDeadlineDays());
        response.setCreatedAt(entity.getCreatedAt());
        response.setUpdatedAt(entity.getUpdatedAt());

        return response;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getServicePackageId() {
        return servicePackageId;
    }

    public void setServicePackageId(Long servicePackageId) {
        this.servicePackageId = servicePackageId;
    }

    public Integer getRevisionQuota() {
        return revisionQuota;
    }

    public void setRevisionQuota(Integer revisionQuota) {
        this.revisionQuota = revisionQuota;
    }

    public Integer getRevisionDeadlineDays() {
        return revisionDeadlineDays;
    }

    public void setRevisionDeadlineDays(Integer revisionDeadlineDays) {
        this.revisionDeadlineDays = revisionDeadlineDays;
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