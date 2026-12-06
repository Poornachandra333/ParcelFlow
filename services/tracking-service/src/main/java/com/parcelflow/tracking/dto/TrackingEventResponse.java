package com.parcelflow.tracking.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.parcelflow.tracking.entity.TrackingStatus;

public record TrackingEventResponse(
        Long id,
        long shipmentId,
        TrackingStatus status,
        long actorUserId,
        String description,
        String locationLabel,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant eventAt,
        Instant recordedAt) {
}
