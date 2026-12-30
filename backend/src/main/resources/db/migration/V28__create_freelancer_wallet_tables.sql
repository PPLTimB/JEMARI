CREATE TABLE freelancer_wallets (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    freelancer_profile_id BIGINT NOT NULL,
    available_balance DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    total_earned DECIMAL(15,2) NOT NULL DEFAULT 0.00,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_freelancer_wallets_profile UNIQUE (freelancer_profile_id),
    CONSTRAINT fk_freelancer_wallets_profile
        FOREIGN KEY (freelancer_profile_id) REFERENCES freelancer_profiles(id),
    CONSTRAINT chk_freelancer_wallets_available_nonneg CHECK (available_balance >= 0),
    CONSTRAINT chk_freelancer_wallets_earned_nonneg CHECK (total_earned >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE wallet_withdrawals (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    amount DECIMAL(15,2) NOT NULL,
    method_name VARCHAR(50) NOT NULL,
    account_number VARCHAR(50) NOT NULL,
    account_holder VARCHAR(150) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DIAJUKAN',
    note TEXT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_wallet_withdrawals_wallet
        FOREIGN KEY (wallet_id) REFERENCES freelancer_wallets(id),
    CONSTRAINT chk_wallet_withdrawals_amount_pos CHECK (amount > 0),
    INDEX idx_wallet_withdrawals_wallet_created (wallet_id, created_at),
    INDEX idx_wallet_withdrawals_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE wallet_transactions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    escrow_id BIGINT NULL,
    project_id BIGINT NULL,
    withdrawal_id BIGINT NULL,
    type VARCHAR(30) NOT NULL,
    direction VARCHAR(10) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'BERHASIL',
    amount DECIMAL(15,2) NOT NULL,
    balance_before DECIMAL(15,2) NOT NULL,
    balance_after DECIMAL(15,2) NOT NULL,
    description VARCHAR(255) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_wallet_transactions_escrow UNIQUE (escrow_id),
    CONSTRAINT fk_wallet_transactions_wallet
        FOREIGN KEY (wallet_id) REFERENCES freelancer_wallets(id),
    CONSTRAINT fk_wallet_transactions_escrow
        FOREIGN KEY (escrow_id) REFERENCES escrow_transactions(id),
    CONSTRAINT fk_wallet_transactions_project
        FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_wallet_transactions_withdrawal
        FOREIGN KEY (withdrawal_id) REFERENCES wallet_withdrawals(id),
    CONSTRAINT chk_wallet_transactions_amount_pos CHECK (amount > 0),
    CONSTRAINT chk_wallet_transactions_direction CHECK (direction IN ('CREDIT', 'DEBIT')),
    INDEX idx_wallet_transactions_wallet_created (wallet_id, created_at),
    INDEX idx_wallet_transactions_type (type),
    INDEX idx_wallet_transactions_withdrawal (withdrawal_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
