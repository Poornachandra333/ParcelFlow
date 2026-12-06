CREATE TABLE shipments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tracking_number VARCHAR(34) NOT NULL,
    customer_id BIGINT NOT NULL,
    recipient_full_name VARCHAR(120) NOT NULL,
    recipient_phone_number VARCHAR(32) NOT NULL,
    pickup_address VARCHAR(500) NOT NULL,
    delivery_address VARCHAR(500) NOT NULL,
    package_description VARCHAR(500) NOT NULL,
    package_weight_kg DECIMAL(8, 3) NOT NULL,
    booking_status VARCHAR(16) NOT NULL DEFAULT 'CREATED',
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_shipments PRIMARY KEY (id),
    CONSTRAINT uq_shipments_tracking_number UNIQUE (tracking_number),
    CONSTRAINT chk_shipments_weight_positive CHECK (package_weight_kg > 0),
    CONSTRAINT chk_shipments_booking_status CHECK (booking_status IN ('CREATED')),
    INDEX idx_shipments_customer_created (customer_id, created_at)
) ENGINE=InnoDB;
