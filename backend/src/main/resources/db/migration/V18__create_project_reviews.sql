-- PBI-16 (JRI-29): Rating dan Ulasan Proyek Selesai (UC-16)
-- Tabel untuk menyimpan rating bintang dan ulasan UMKM terhadap proyek selesai

CREATE TABLE IF NOT EXISTS project_reviews (
    id                    BIGINT    NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id            BIGINT    NOT NULL,
    umkm_user_id          BIGINT    NOT NULL,
    freelancer_user_id    BIGINT    NOT NULL,
    freelancer_profile_id BIGINT    NOT NULL,
    rating                TINYINT   NOT NULL,
    comment               TEXT      NOT NULL,
    created_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_project_reviews_project_id
        UNIQUE (project_id),
    CONSTRAINT fk_project_reviews_project
        FOREIGN KEY (project_id) REFERENCES projects(id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_project_reviews_umkm_user
        FOREIGN KEY (umkm_user_id) REFERENCES users(id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_project_reviews_freelancer_user
        FOREIGN KEY (freelancer_user_id) REFERENCES users(id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_project_reviews_freelancer_profile
        FOREIGN KEY (freelancer_profile_id) REFERENCES freelancer_profiles(id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_project_reviews_rating
        CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_project_reviews_freelancer_profile_id ON project_reviews(freelancer_profile_id);
CREATE INDEX idx_project_reviews_freelancer_user_id ON project_reviews(freelancer_user_id);
CREATE INDEX idx_project_reviews_umkm_user_id ON project_reviews(umkm_user_id);
