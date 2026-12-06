package com.parcelflow.notification.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TrackingEventSummary(
        long id,
        long shipmentId,
        String status,
        long actorUserId,
        String description,
        Instant eventAt) {
}
