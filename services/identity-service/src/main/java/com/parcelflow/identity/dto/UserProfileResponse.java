package com.parcelflow.identity.dto;

import com.parcelflow.identity.entity.IdentityRole;

public record UserProfileResponse(long id, String fullName, String email, IdentityRole role) {
}
