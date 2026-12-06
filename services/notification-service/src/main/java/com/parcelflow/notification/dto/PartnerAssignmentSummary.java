package com.parcelflow.notification.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PartnerAssignmentSummary(
        long shipmentId,
        String assignmentStatus,
        String dispatchStatus,
        ShipmentDetailsSummary shipment) {
}
