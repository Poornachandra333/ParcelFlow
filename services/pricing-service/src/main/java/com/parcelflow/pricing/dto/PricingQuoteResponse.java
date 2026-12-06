package com.parcelflow.pricing.dto;

import java.math.BigDecimal;

public record PricingQuoteResponse(
        String currency,
        BigDecimal packageWeightKg,
        DeliveryZone deliveryZone,
        DeliverySpeed deliverySpeed,
        BigDecimal baseCharge,
        BigDecimal weightCharge,
        BigDecimal distanceCharge,
        BigDecimal speedSurcharge,
        BigDecimal totalAmount) {
}
