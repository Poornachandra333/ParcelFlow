package com.parcelflow.shipment.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateShipmentRequest(
        @NotBlank @Size(max = 120) String recipientFullName,
        @NotBlank @Size(max = 32) String recipientPhoneNumber,
        @NotBlank @Size(max = 500) String pickupAddress,
        @NotBlank @Size(max = 500) String deliveryAddress,
        @NotBlank @Size(max = 500) String packageDescription,
        @NotNull @DecimalMin(value = "0.001") @Digits(integer = 5, fraction = 3) BigDecimal packageWeightKg) {
}
