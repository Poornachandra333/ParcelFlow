package com.parcelflow.pricing.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

public record PricingQuoteRequest(
        @NotNull
        @DecimalMin(value = "0.001", message = "must be greater than zero")
        @Digits(integer = 5, fraction = 3)
        BigDecimal packageWeightKg,
        @NotNull DeliveryZone deliveryZone,
        @NotNull DeliverySpeed deliverySpeed) {
}
