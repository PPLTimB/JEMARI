
-- PBI 19: Lamaran Freelancer

CREATE TABLE applications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    request_id BIGINT NOT NULL,
    freelancer_profile_id BIGINT NOT NULL,
    cover_letter TEXT NOT NULL,
    offered_price DECIMAL(15, 2) NOT NULL,
    estimated_duration INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uq_applications_request_freelancer
        UNIQUE (request_id, freelancer_profile_id),

    CONSTRAINT fk_applications_request
        FOREIGN KEY (request_id) REFERENCES requests(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_applications_freelancer_profile
        FOREIGN KEY (freelancer_profile_id) REFERENCES freelancer_profiles(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_applications_status
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED', 'WITHDRAWN')),

    CONSTRAINT chk_applications_offered_price
        CHECK (offered_price > 0),

    CONSTRAINT chk_applications_estimated_duration
        CHECK (estimated_duration >= 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_applications_request_id
    ON applications(request_id);

CREATE INDEX idx_applications_freelancer_profile_id
    ON applications(freelancer_profile_id);

CREATE INDEX idx_applications_status
    ON applications(status);