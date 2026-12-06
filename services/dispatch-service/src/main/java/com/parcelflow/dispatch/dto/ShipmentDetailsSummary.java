package com.parcelflow.dispatch.dto;

import java.math.BigDecimal;

public record ShipmentDetailsSummary(
        Long customerId,
        String trackingNumber,
        String recipientFullName,
        String recipientPhoneNumber,
        String pickupAddress,
        String deliveryAddress,
        String packageDescription,
        BigDecimal packageWeightKg) {
}
