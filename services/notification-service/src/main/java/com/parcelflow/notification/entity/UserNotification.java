package com.parcelflow.notification.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_notifications", indexes = {
        @Index(name = "idx_notifications_recipient_created", columnList = "recipient_user_id,created_at,id"),
        @Index(name = "uk_notifications_source_event", columnList = "recipient_user_id,source_event_id", unique = true)
})
public class UserNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_user_id", nullable = false)
    private long recipientUserId;

    @Column(name = "created_by_user_id", nullable = false)
    private long createdByUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private NotificationType type;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "resource_type", length = 32)
    private String resourceType;

    @Column(name = "resource_id")
    private Long resourceId;

    @Column(name = "source_event_id")
    private Long sourceEventId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "read_at")
    private Instant readAt;

    protected UserNotification() {
    }

    public UserNotification(
            long recipientUserId,
            long createdByUserId,
            NotificationType type,
            String title,
            String message,
            String resourceType,
            Long resourceId,
            Long sourceEventId) {
        this.recipientUserId = recipientUserId;
        this.createdByUserId = createdByUserId;
        this.type = type;
        this.title = title.trim();
        this.message = message.trim();
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.sourceEventId = sourceEventId;
    }

    public void markRead(Instant readAt) {
        if (this.readAt == null) {
            this.readAt = readAt;
        }
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public long getRecipientUserId() {
        return recipientUserId;
    }

    public long getCreatedByUserId() {
        return createdByUserId;
    }

    public NotificationType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getResourceType() {
        return resourceType;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public Long getSourceEventId() {
        return sourceEventId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getReadAt() {
        return readAt;
    }
}
