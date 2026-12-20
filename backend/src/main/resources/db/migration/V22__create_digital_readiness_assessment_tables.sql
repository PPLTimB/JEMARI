
-- PBI 22 (JRI-35): Penilaian Kesiapan Digital UMKM

CREATE TABLE digital_readiness_assessments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    umkm_profile_id BIGINT NOT NULL,
    total_score DECIMAL(5,2) NULL,
    readiness_level VARCHAR(30) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED',
    assessed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uq_digital_readiness_profile
        UNIQUE (umkm_profile_id),

    CONSTRAINT fk_digital_readiness_profile
        FOREIGN KEY (umkm_profile_id)
        REFERENCES umkm_profiles(id)
        ON DELETE CASCADE
);

CREATE TABLE digital_readiness_answers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    assessment_id BIGINT NOT NULL,
    question_code VARCHAR(50) NOT NULL,
    answer_value VARCHAR(255) NOT NULL,
    answer_score INT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    PRIMARY KEY (id),

    CONSTRAINT uq_digital_readiness_question
        UNIQUE (assessment_id, question_code),

    CONSTRAINT fk_digital_readiness_answer_assessment
        FOREIGN KEY (assessment_id)
        REFERENCES digital_readiness_assessments(id)
        ON DELETE CASCADE
);
