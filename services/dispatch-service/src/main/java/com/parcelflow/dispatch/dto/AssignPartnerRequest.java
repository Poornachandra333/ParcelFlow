package com.parcelflow.dispatch.dto;

import jakarta.validation.constraints.Positive;

public record AssignPartnerRequest(@Positive long partnerUserId) {
}
