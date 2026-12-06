package com.parcelflow.dispatch.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ShipmentDetailsResponse(
        long id,
        long customerId,
        String trackingNumber,
        String recipientFullName,
        String recipientPhoneNumber,
        String pickupAddress,
        String deliveryAddress,
        String packageDescription,
        BigDecimal packageWeightKg) {

    public ShipmentDetailsSummary summary() {
        return new ShipmentDetailsSummary(
                customerId,
                trackingNumber,
                recipientFullName,
                recipientPhoneNumber,
                pickupAddress,
                deliveryAddress,
                packageDescription,
                packageWeightKg);
    }
}
