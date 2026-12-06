CREATE TABLE user_notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recipient_user_id BIGINT NOT NULL,
    created_by_user_id BIGINT NOT NULL,
    type VARCHAR(32) NOT NULL,
    title VARCHAR(120) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    resource_type VARCHAR(32) NULL,
    resource_id BIGINT NULL,
    source_event_id BIGINT NULL,
    created_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    read_at TIMESTAMP(6) NULL,
    PRIMARY KEY (id),
    INDEX idx_notifications_recipient_created (recipient_user_id, created_at, id),
    INDEX idx_notifications_read_created (recipient_user_id, read_at, created_at),
    UNIQUE INDEX uk_notifications_source_event (recipient_user_id, source_event_id)
);
