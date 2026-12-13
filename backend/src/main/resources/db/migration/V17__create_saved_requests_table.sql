-- PBI 17: Daftar & Detail Request Terbuka serta Request Tersimpan Freelancer (UC-19, UC-20, FR-10)

CREATE TABLE IF NOT EXISTS saved_requests (
    id                    BIGINT    NOT NULL AUTO_INCREMENT PRIMARY KEY,
    freelancer_profile_id BIGINT    NOT NULL,
    request_id            BIGINT    NOT NULL,
    note                  TEXT      NULL,
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_saved_requests_freelancer_profile
        FOREIGN KEY (freelancer_profile_id) REFERENCES freelancer_profiles(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_saved_requests_request
        FOREIGN KEY (request_id) REFERENCES requests(id)
        ON DELETE CASCADE,
    CONSTRAINT uq_saved_requests_freelancer_request
        UNIQUE (freelancer_profile_id, request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_saved_requests_freelancer_profile_id ON saved_requests(freelancer_profile_id);
CREATE INDEX idx_saved_requests_request_id ON saved_requests(request_id);
