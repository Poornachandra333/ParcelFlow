package com.parcelflow.dispatch.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReassignPartnerRequest(
        @Positive long partnerUserId,
        @NotBlank @Size(max = 500) String reason) {
}
