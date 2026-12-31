package com.jemari.revisionterms.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "revision_terms")
public class RevisionTerm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "service_package_id", nullable = false, unique = true)
    private Long servicePackageId;

    @Column(name = "revision_quota", nullable = false)
    private Integer revisionQuota;

    @Column(name = "revision_deadline_days", nullable = false)
    private Integer revisionDeadlineDays;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public RevisionTerm() {
    }

    public RevisionTerm(
            Long servicePackageId,
            Integer revisionQuota,
            Integer revisionDeadlineDays) {
        this.servicePackageId = servicePackageId;
        this.revisionQuota = revisionQuota;
        this.revisionDeadlineDays = revisionDeadlineDays;
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}