CREATE TABLE identity_users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(32) NOT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT pk_identity_users PRIMARY KEY (id),
    CONSTRAINT uq_identity_users_email UNIQUE (email),
    CONSTRAINT chk_identity_users_role CHECK (role IN ('CUSTOMER', 'ADMIN', 'DELIVERY_PARTNER'))
) ENGINE=InnoDB;
