-- PBI-28 (JRI-41): Kelola Akun Pengguna oleh Admin (UC-25, FR-15)
-- Tabel log audit perubahan status dan siklus hidup akun pengguna (UMKM & FREELANCER).

CREATE TABLE IF NOT EXISTS user_status_logs (
    id             BIGINT       NOT NULL AUTO_INCREMENT PRIMARY KEY,
    admin_user_id  BIGINT       NOT NULL,
    target_user_id BIGINT       NULL,
    target_email   VARCHAR(255) NOT NULL,
    target_role    VARCHAR(20)  NOT NULL,
    action         VARCHAR(20)  NOT NULL,
    old_status     VARCHAR(20)  NULL,
    new_status     VARCHAR(20)  NULL,
    reason         TEXT         NULL,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_status_logs_admin
        FOREIGN KEY (admin_user_id) REFERENCES users(id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_user_status_logs_target
        FOREIGN KEY (target_user_id) REFERENCES users(id)
        ON DELETE SET NULL,
    CONSTRAINT chk_user_status_logs_target_role
        CHECK (target_role IN ('UMKM', 'FREELANCER', 'ADMIN')),
    CONSTRAINT chk_user_status_logs_action
        CHECK (action IN ('CREATE', 'ACTIVATE', 'DEACTIVATE', 'DELETE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_user_status_logs_admin_user_id ON user_status_logs(admin_user_id);
CREATE INDEX idx_user_status_logs_target_user_id ON user_status_logs(target_user_id);
CREATE INDEX idx_user_status_logs_action ON user_status_logs(action);
CREATE INDEX idx_user_status_logs_created_at ON user_status_logs(created_at);
