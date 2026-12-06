package com.parcelflow.tracking.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PartnerAssignmentResponse(
        long assignmentId,
        long shipmentId,
        String assignmentStatus,
        String dispatchStatus,
        Instant assignedAt,
        Long assignedByUserId) {
}
