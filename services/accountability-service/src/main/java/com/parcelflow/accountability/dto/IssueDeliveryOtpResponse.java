package com.parcelflow.accountability.dto;

import java.time.Instant;

public record IssueDeliveryOtpResponse(long shipmentId, String code, Instant expiresAt) {
}
