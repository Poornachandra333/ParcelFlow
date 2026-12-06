package com.parcelflow.notification.dto;

import java.time.Instant;

import com.parcelflow.notification.entity.NotificationType;

public record NotificationResponse(
        long id,
        long recipientUserId,
        long createdByUserId,
        NotificationType type,
        String title,
        String message,
        String resourceType,
        Long resourceId,
        Long sourceEventId,
        Instant createdAt,
        Instant readAt) {
}
