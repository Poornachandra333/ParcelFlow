package com.parcelflow.accountability.dto;

import java.time.Instant;

import com.parcelflow.accountability.entity.DisputeCategory;
import com.parcelflow.accountability.entity.DisputeStatus;

public record DisputeResponse(
        long id,
        long shipmentId,
        long customerUserId,
        DisputeCategory category,
        DisputeStatus status,
        String description,
        String resolutionNote,
        Long resolvedByUserId,
        Instant createdAt,
        Instant updatedAt) {
}
