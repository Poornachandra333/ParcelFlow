package com.parcelflow.accountability.dto;

import com.parcelflow.accountability.entity.DisputeCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record OpenDisputeRequest(
        @NotNull DisputeCategory category,
        @NotBlank @Size(max = 2000) String description) {
}
