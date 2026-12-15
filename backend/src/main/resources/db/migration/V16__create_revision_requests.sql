-- PBI-15 (JRI-28): Mengajukan Revisi (UC-14)
-- Tabel untuk menyimpan permintaan revisi dari UMKM terhadap pesanan

CREATE TABLE IF NOT EXISTS revision_requests (
    id                BIGINT      NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_id          BIGINT      NOT NULL,
    requester_user_id BIGINT      NOT NULL,
    notes             TEXT        NOT NULL,
    status            VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    created_at        TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    withdrawn_at      TIMESTAMP   NULL,
    CONSTRAINT fk_revision_requests_requester_user
        FOREIGN KEY (requester_user_id) REFERENCES users(id)
        ON DELETE RESTRICT,
    CONSTRAINT chk_revision_requests_status
        CHECK (status IN ('SUBMITTED', 'WITHDRAWN'))
    -- CATATAN FOREIGN KEY:
    -- Tabel pesanan/order milik Arsya (PBI-13/PBI-23) belum tersedia di basis branch ini.
    -- Foreign key untuk order_id sengaja belum dibuat dan akan ditambahkan setelah modul pesanan siap.
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_revision_requests_order_id ON revision_requests(order_id);
CREATE INDEX idx_revision_requests_requester_user_id ON revision_requests(requester_user_id);
CREATE INDEX idx_revision_requests_status ON revision_requests(status);
