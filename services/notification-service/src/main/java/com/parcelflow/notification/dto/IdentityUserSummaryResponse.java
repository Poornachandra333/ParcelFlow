package com.parcelflow.notification.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record IdentityUserSummaryResponse(long id, String fullName, String role) {
}
