CREATE TABLE revision_terms (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    service_package_id BIGINT NOT NULL,
    revision_quota INT NOT NULL,
    revision_deadline_days INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_revision_terms_service_package
        UNIQUE (service_package_id),

    CONSTRAINT fk_revision_terms_service_package
        FOREIGN KEY (service_package_id)
        REFERENCES service_packages(id)
        ON DELETE CASCADE
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;