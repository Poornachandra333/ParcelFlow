package com.parcelflow.accountability.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record VerifyDeliveryOtpRequest(
        @NotBlank @Pattern(regexp = "[0-9]{6}") String code) {
}
