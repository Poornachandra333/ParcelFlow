CREATE TABLE delivery_partner_profiles (
    identity_user_id BIGINT NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    verification_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    active BIT(1) NOT NULL DEFAULT b'1',
    verified_by_user_id BIGINT NULL,
    verified_at TIMESTAMP(6) NULL,
    rejection_reason VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_delivery_partner_profiles PRIMARY KEY (identity_user_id),
    CONSTRAINT chk_partner_verification_status
        CHECK (verification_status IN ('PENDING', 'VERIFIED', 'REJECTED')),
    INDEX idx_partner_verification_active (verification_status, active)
) ENGINE=InnoDB;

CREATE TABLE dispatch_records (
    id BIGINT NOT NULL AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'UNASSIGNED',
    current_partner_id BIGINT NULL,
    last_change_reason VARCHAR(500) NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_dispatch_records PRIMARY KEY (id),
    CONSTRAINT uq_dispatch_shipment UNIQUE (shipment_id),
    CONSTRAINT fk_dispatch_current_partner
        FOREIGN KEY (current_partner_id) REFERENCES delivery_partner_profiles (identity_user_id),
    CONSTRAINT chk_dispatch_status
        CHECK (status IN ('UNASSIGNED', 'ASSIGNED', 'ACCEPTED', 'REASSIGNMENT_REQUIRED', 'CANCELLED')),
    INDEX idx_dispatch_status_updated (status, updated_at)
) ENGINE=InnoDB;

CREATE TABLE dispatch_assignments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    dispatch_id BIGINT NOT NULL,
    partner_user_id BIGINT NOT NULL,
    assigned_by_user_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL,
    reason VARCHAR(500) NULL,
    assigned_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_dispatch_assignments PRIMARY KEY (id),
    CONSTRAINT fk_assignment_dispatch
        FOREIGN KEY (dispatch_id) REFERENCES dispatch_records (id),
    CONSTRAINT fk_assignment_partner
        FOREIGN KEY (partner_user_id) REFERENCES delivery_partner_profiles (identity_user_id),
    CONSTRAINT chk_assignment_status
        CHECK (status IN ('ASSIGNED', 'ACCEPTED', 'REJECTED', 'SUPERSEDED', 'CANCELLED')),
    INDEX idx_assignment_dispatch_time (dispatch_id, assigned_at),
    INDEX idx_assignment_partner_status (partner_user_id, status, assigned_at)
) ENGINE=InnoDB;
