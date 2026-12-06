package com.parcelflow.tracking.dto;

import java.math.BigDecimal;

import com.parcelflow.tracking.entity.TrackingStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTrackingEventRequest(
        @NotNull TrackingStatus status,
        @Size(max = 500) String description,
        @Size(max = 200) String locationLabel,
        @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude) {
}
