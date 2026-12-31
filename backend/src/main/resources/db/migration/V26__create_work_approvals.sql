-- PBI-24 / JRI-37 Tahap 2: work approval (UMKM menyetujui hasil kerja -> lepas pembayaran kedua escrow)
-- Skema dibuat lewat Flyway karena spring.jpa.hibernate.ddl-auto=validate (tidak boleh auto-DDL).
-- Versi tertinggi sebelumnya: V13.

CREATE TABLE work_approvals (
    id BIGINT NOT NULL AUTO_INCREMENT,
    project_id BIGINT NOT NULL,
    approved_by_user_id BIGINT NOT NULL,
    approved_at TIMESTAMP NOT NULL,
    note VARCHAR(500) NULL,
    amount_released DECIMAL(15, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL,

    PRIMARY KEY (id),

    CONSTRAINT uq_work_approvals_project UNIQUE (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;