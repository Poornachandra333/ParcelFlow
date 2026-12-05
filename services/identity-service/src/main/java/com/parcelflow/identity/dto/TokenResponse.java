package com.parcelflow.identity.dto;

public record TokenResponse(String accessToken, String tokenType, long expiresIn) {
}
