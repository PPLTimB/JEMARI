CREATE TABLE IF NOT EXISTS escrow_transactions (
    id             BIGINT        NOT NULL AUTO_INCREMENT PRIMARY KEY,
    project_id     BIGINT        NOT NULL,
    total_amount   DECIMAL(15,2) NOT NULL,
    dp_amount      DECIMAL(15,2) NOT NULL,
    status         VARCHAR(30)   NOT NULL DEFAULT 'DITAHAN',
    paid_at        TIMESTAMP     NULL,
    released_at    TIMESTAMP     NULL,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT uq_escrow_transactions_project
        UNIQUE (project_id),

    CONSTRAINT fk_escrow_transactions_project
        FOREIGN KEY (project_id) REFERENCES projects(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_escrow_transactions_status
        CHECK (status IN ('DITAHAN', 'DILEPAS', 'DIBATALKAN')),

    CONSTRAINT chk_escrow_transactions_amount
        CHECK (total_amount > 0 AND dp_amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_escrow_transactions_project_id ON escrow_transactions(project_id);
CREATE INDEX idx_escrow_transactions_status ON escrow_transactions(status);