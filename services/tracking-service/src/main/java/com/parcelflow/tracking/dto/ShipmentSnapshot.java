package com.parcelflow.tracking.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ShipmentSnapshot(
        long id,
        String trackingNumber,
        long customerId,
        Instant createdAt) {
}
