package com.parcelflow.dispatch.dto;

import java.time.Instant;

import com.parcelflow.dispatch.entity.DispatchStatus;

public record DispatchResponse(
        long id,
        long shipmentId,
        DispatchStatus status,
        Long currentPartnerId,
        String lastChangeReason,
        ShipmentDetailsSummary shipment,
        Instant createdAt,
        Instant updatedAt) {
}
