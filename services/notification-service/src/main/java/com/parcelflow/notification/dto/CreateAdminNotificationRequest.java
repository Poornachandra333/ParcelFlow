package com.parcelflow.notification.dto;

import com.parcelflow.notification.entity.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateAdminNotificationRequest(
        @NotNull @Positive Long recipientUserId,
        @NotNull NotificationType type,
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 1000) String message,
        @Pattern(regexp = "[A-Z_]{1,32}") String resourceType,
        @Positive Long resourceId) {
}
