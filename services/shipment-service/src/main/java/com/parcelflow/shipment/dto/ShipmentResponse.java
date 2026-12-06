package com.parcelflow.shipment.dto;

import java.math.BigDecimal;
import java.time.Instant;

import com.parcelflow.shipment.entity.BookingStatus;

public record ShipmentResponse(
        long id,
        String trackingNumber,
        long customerId,
        String recipientFullName,
        String recipientPhoneNumber,
        String pickupAddress,
        String deliveryAddress,
        String packageDescription,
        BigDecimal packageWeightKg,
        BookingStatus bookingStatus,
        Instant createdAt,
        Instant updatedAt) {
}
