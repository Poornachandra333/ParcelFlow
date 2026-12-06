package com.parcelflow.dispatch.dto;

import java.time.Instant;

import com.parcelflow.dispatch.entity.AssignmentStatus;
import com.parcelflow.dispatch.entity.DispatchStatus;

public record PartnerAssignmentResponse(
        long assignmentId,
        long shipmentId,
        AssignmentStatus assignmentStatus,
        DispatchStatus dispatchStatus,
        Instant assignedAt,
        long assignedByUserId,
        ShipmentDetailsSummary shipment) {
}
