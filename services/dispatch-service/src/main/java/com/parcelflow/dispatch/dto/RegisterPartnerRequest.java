package com.parcelflow.dispatch.dto;

import jakarta.validation.constraints.Positive;

public record RegisterPartnerRequest(@Positive long identityUserId) {
}
