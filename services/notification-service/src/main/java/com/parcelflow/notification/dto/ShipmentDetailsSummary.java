package com.parcelflow.notification.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ShipmentDetailsSummary(Long customerId, String trackingNumber) {
}
