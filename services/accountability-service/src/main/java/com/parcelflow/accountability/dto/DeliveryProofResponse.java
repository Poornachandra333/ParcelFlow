package com.parcelflow.accountability.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.parcelflow.accountability.entity.DeliveryProofType;

public record DeliveryProofResponse(
        long id,
        long shipmentId,
        long partnerUserId,
        DeliveryProofType proofType,
        String recipientName,
        String notes,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant recordedAt) {
}
