
CREATE TABLE paid_addons (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    service_package_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    price DECIMAL(12, 2) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_paid_addons_service_package
        FOREIGN KEY (service_package_id)
        REFERENCES service_packages(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_paid_addons_price
        CHECK (price > 0)
);

CREATE INDEX idx_paid_addons_service_package
    ON paid_addons(service_package_id);

CREATE INDEX idx_paid_addons_active
    ON paid_addons(is_active);
