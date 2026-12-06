package com.parcelflow.accountability.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ShipmentSnapshot(long id, long customerId) {
}
