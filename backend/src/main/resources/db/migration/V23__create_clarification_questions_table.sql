-- PBI 18 (JRI-31): Pertanyaan Klarifikasi pada Request Kebutuhan Jasa (FR-10 poin 2, UC-10)

CREATE TABLE IF NOT EXISTS clarification_questions (
    id                    BIGINT    NOT NULL AUTO_INCREMENT PRIMARY KEY,
    request_id            BIGINT    NOT NULL,
    freelancer_profile_id BIGINT    NOT NULL,
    question              TEXT      NOT NULL,
    answer                TEXT      NULL,
    answered_at           TIMESTAMP NULL,
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_clarification_questions_request
        FOREIGN KEY (request_id) REFERENCES requests(id)
        ON DELETE CASCADE,
    CONSTRAINT fk_clarification_questions_freelancer_profile
        FOREIGN KEY (freelancer_profile_id) REFERENCES freelancer_profiles(id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_clarification_questions_request_id
    ON clarification_questions(request_id);

CREATE INDEX idx_clarification_questions_freelancer_profile_id
    ON clarification_questions(freelancer_profile_id);
