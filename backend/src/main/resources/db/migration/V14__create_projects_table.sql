CREATE TABLE IF NOT EXISTS projects (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    umkm_profile_id     BIGINT        NOT NULL,
    service_package_id  BIGINT        NOT NULL,
    application_id      BIGINT        NULL,
    price               DECIMAL(15,2) NOT NULL,
    notes               TEXT          NULL,
    status              VARCHAR(30)   NOT NULL DEFAULT 'MENUNGGU_PEMBAYARAN',
    created_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_projects_umkm_profile
        FOREIGN KEY (umkm_profile_id) REFERENCES umkm_profiles(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_projects_service_package
        FOREIGN KEY (service_package_id) REFERENCES service_packages(id)
        ON DELETE RESTRICT,

    CONSTRAINT fk_projects_application
        FOREIGN KEY (application_id) REFERENCES applications(id)
        ON DELETE SET NULL,

    CONSTRAINT chk_projects_status
        CHECK (status IN ('MENUNGGU_PEMBAYARAN', 'BERJALAN', 'SELESAI', 'DIBATALKAN')),

    CONSTRAINT chk_projects_price
        CHECK (price > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_projects_umkm_profile_id ON projects(umkm_profile_id);
CREATE INDEX idx_projects_service_package_id ON projects(service_package_id);
CREATE INDEX idx_projects_application_id ON projects(application_id);
CREATE INDEX idx_projects_status ON projects(status);