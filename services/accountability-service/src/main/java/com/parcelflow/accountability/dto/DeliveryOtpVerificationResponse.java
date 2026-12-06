package com.parcelflow.accountability.dto;

import java.time.Instant;

public record DeliveryOtpVerificationResponse(long shipmentId, boolean verified, Instant verifiedAt) {
}
