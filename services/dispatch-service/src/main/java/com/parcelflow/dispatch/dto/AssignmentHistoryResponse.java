package com.parcelflow.dispatch.dto;

import java.time.Instant;

import com.parcelflow.dispatch.entity.AssignmentStatus;

public record AssignmentHistoryResponse(
        long id,
        long partnerUserId,
        long assignedByUserId,
        AssignmentStatus status,
        String reason,
        Instant assignedAt,
        Instant updatedAt) {
}
