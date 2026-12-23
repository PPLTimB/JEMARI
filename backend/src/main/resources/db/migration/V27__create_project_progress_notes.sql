-- PBI 26: Catatan Progres Pekerjaan Freelancer

CREATE TABLE IF NOT EXISTS project_progress_notes (
    id                  BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id          BIGINT        NOT NULL,
    freelancer_user_id  BIGINT        NOT NULL,
    title               VARCHAR(150)  NOT NULL,
    description         TEXT          NOT NULL,
    progress_percentage INT           NOT NULL DEFAULT 0,
    attachment_url      VARCHAR(500)  NULL,
    created_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_progress_notes_project
        FOREIGN KEY (project_id) REFERENCES projects(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_progress_notes_freelancer_user
        FOREIGN KEY (freelancer_user_id) REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_progress_notes_percentage
        CHECK (progress_percentage >= 0 AND progress_percentage <= 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_progress_notes_project_id ON project_progress_notes(project_id);
CREATE INDEX idx_progress_notes_freelancer_user_id ON project_progress_notes(freelancer_user_id);
