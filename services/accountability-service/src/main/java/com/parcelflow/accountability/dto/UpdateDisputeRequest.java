package com.parcelflow.accountability.dto;

import com.parcelflow.accountability.entity.DisputeStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateDisputeRequest(
        @NotNull DisputeStatus status,
        @Size(max = 1000) String resolutionNote) {
}
