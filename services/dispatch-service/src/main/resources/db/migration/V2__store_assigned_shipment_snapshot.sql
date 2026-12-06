ALTER TABLE dispatch_records
    ADD COLUMN customer_id BIGINT NULL,
    ADD COLUMN tracking_number VARCHAR(34) NULL,
    ADD COLUMN recipient_full_name VARCHAR(120) NULL,
    ADD COLUMN recipient_phone_number VARCHAR(32) NULL,
    ADD COLUMN pickup_address VARCHAR(500) NULL,
    ADD COLUMN delivery_address VARCHAR(500) NULL,
    ADD COLUMN package_description VARCHAR(500) NULL,
    ADD COLUMN package_weight_kg DECIMAL(8, 3) NULL;
