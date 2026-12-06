package com.parcelflow.identity.dto;

import com.parcelflow.identity.entity.IdentityRole;

public record IdentityUserSummaryResponse(long id, String fullName, IdentityRole role) {
}
