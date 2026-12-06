CREATE TABLE delivery_otp_challenges (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    customer_user_id BIGINT NOT NULL,
    code_hash VARCHAR(100) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    expires_at TIMESTAMP(6) NOT NULL,
    verified_at TIMESTAMP(6) NULL,
    verified_by_partner_id BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_delivery_otp_shipment UNIQUE (shipment_id),
    CONSTRAINT chk_delivery_otp_attempts CHECK (attempt_count BETWEEN 0 AND 5),
    INDEX idx_delivery_otp_expiry (expires_at)
);

CREATE TABLE delivery_proofs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    partner_user_id BIGINT NOT NULL,
    proof_type VARCHAR(40) NOT NULL,
    recipient_name VARCHAR(150) NULL,
    notes VARCHAR(500) NULL,
    latitude DECIMAL(9, 6) NULL,
    longitude DECIMAL(9, 6) NULL,
    recorded_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_delivery_proof_shipment UNIQUE (shipment_id),
    CONSTRAINT chk_proof_latitude CHECK (latitude IS NULL OR latitude BETWEEN -90 AND 90),
    CONSTRAINT chk_proof_longitude CHECK (longitude IS NULL OR longitude BETWEEN -180 AND 180)
);

CREATE TABLE shipment_disputes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    customer_user_id BIGINT NOT NULL,
    category VARCHAR(24) NOT NULL,
    status VARCHAR(32) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    resolution_note VARCHAR(1000) NULL,
    resolved_by_user_id BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    INDEX idx_dispute_customer_created (customer_user_id, created_at),
    INDEX idx_dispute_status_created (status, created_at),
    INDEX idx_dispute_shipment (shipment_id)
);

CREATE TABLE accountability_audit_events (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    actor_user_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    details VARCHAR(500) NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    INDEX idx_accountability_audit_shipment_time (shipment_id, occurred_at)
);
