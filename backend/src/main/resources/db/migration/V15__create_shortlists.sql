
-- PBI 21 (JRI-34): Pengelolaan shortlist UMKM

CREATE TABLE shortlists (
    id              BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    application_id  BIGINT NOT NULL,
    umkm_profile_id BIGINT NOT NULL,
    notes           TEXT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_shortlists_application
        FOREIGN KEY (application_id) REFERENCES applications(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_shortlists_umkm_profile
        FOREIGN KEY (umkm_profile_id) REFERENCES umkm_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT uq_shortlists_application
        UNIQUE (application_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_shortlists_umkm_profile_id
    ON shortlists(umkm_profile_id);
