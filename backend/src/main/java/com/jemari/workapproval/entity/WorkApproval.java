package com.jemari.workapproval.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Entity approval pekerjaan (work approval) untuk memicu pelepasan dana escrow.
 * Setiap proyek hanya boleh memiliki satu record work approval (UNIQUE constraint on projectId).
 *
 * <p>Skema tabel dikelola oleh Flyway migration V14__create_work_approvals.sql
 * (ddl-auto=validate), bukan auto-DDL.
 */
@Entity
@Table(name = "work_approvals")
public class WorkApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long projectId;  // UNIQUE, disimpan sebagai plain id (tanpa relasi ke entity Project)

    @Column(nullable = false)
    private Long approvedByUserId;  // ID UMKM yang menyetujui

    @Column(nullable = false)
    private LocalDateTime approvedAt;

    @Column(length = 500)
    private String note;  // opsional, maks 500 karakter

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amountReleased;  // total dana yang dilepas (DP + pelunasan), selalu BigDecimal

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    // Constructors
    public WorkApproval() {
        this.createdAt = LocalDateTime.now();
        this.approvedAt = LocalDateTime.now();
    }

    public WorkApproval(Long projectId, Long approvedByUserId, BigDecimal amountReleased, String note) {
        this();
        this.projectId = projectId;
        this.approvedByUserId = approvedByUserId;
        this.amountReleased = amountReleased;
        this.note = note;
    }

    // Getters and Setters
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

    public Long getApprovedByUserId() {
        return approvedByUserId;
    }

    public void setApprovedByUserId(Long approvedByUserId) {
        this.approvedByUserId = approvedByUserId;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public BigDecimal getAmountReleased() {
        return amountReleased;
    }

    public void setAmountReleased(BigDecimal amountReleased) {
        this.amountReleased = amountReleased;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}