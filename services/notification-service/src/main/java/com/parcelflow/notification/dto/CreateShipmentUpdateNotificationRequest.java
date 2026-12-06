package com.parcelflow.notification.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateShipmentUpdateNotificationRequest(@NotNull @Positive Long shipmentId) {
}
