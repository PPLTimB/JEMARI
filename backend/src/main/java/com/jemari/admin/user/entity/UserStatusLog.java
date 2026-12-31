package com.jemari.admin.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Entitas log audit perubahan status/siklus hidup akun pengguna (PBI-28, JRI-41, UC-25).
 *
 * <p>Tidak memakai relasi {@code @ManyToOne User} agar tidak mengikat siklus hidup entity
 * milik modul {@code user} saat penghapusan akun; FK {@code target_user_id} menggunakan
 * {@code ON DELETE SET NULL} dengan snapshot {@code target_email} dan {@code target_role}.
 */
@Entity
@Table(name = "user_status_logs")
public class UserStatusLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "admin_user_id", nullable = false)
    private Long adminUserId;

    @Column(name = "target_user_id")
    private Long targetUserId;

    @Column(name = "target_email", nullable = false, length = 255)
    private String targetEmail;

    @Column(name = "target_role", nullable = false, length = 20)
    private String targetRole;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private UserStatusAction action;

    @Column(name = "old_status", length = 20)
    private String oldStatus;

    @Column(name = "new_status", length = 20)
    private String newStatus;

    @Column(columnDefinition = "TEXT")
    private String reason;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public UserStatusLog() {
    }

    public UserStatusLog(
            Long adminUserId,
            Long targetUserId,
            String targetEmail,
            String targetRole,
            UserStatusAction action,
            String oldStatus,
            String newStatus,
            String reason
    ) {
        this.adminUserId = adminUserId;
        this.targetUserId = targetUserId;
        this.targetEmail = targetEmail;
        this.targetRole = targetRole;
        this.action = action;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.reason = reason;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getAdminUserId() {
        return adminUserId;
    }

    public void setAdminUserId(Long adminUserId) {
        this.adminUserId = adminUserId;
    }

    public Long getTargetUserId() {
        return targetUserId;
    }

    public void setTargetUserId(Long targetUserId) {
        this.targetUserId = targetUserId;
    }

    public String getTargetEmail() {
        return targetEmail;
    }

    public void setTargetEmail(String targetEmail) {
        this.targetEmail = targetEmail;
    }

    public String getTargetRole() {
        return targetRole;
    }

    public void setTargetRole(String targetRole) {
        this.targetRole = targetRole;
    }

    public UserStatusAction getAction() {
        return action;
    }

    public void setAction(UserStatusAction action) {
        this.action = action;
    }

    public String getOldStatus() {
        return oldStatus;
    }

    public void setOldStatus(String oldStatus) {
        this.oldStatus = oldStatus;
    }

    public String getNewStatus() {
        return newStatus;
    }

    public void setNewStatus(String newStatus) {
        this.newStatus = newStatus;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
