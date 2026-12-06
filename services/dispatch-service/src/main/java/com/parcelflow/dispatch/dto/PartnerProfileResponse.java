package com.parcelflow.dispatch.dto;

import java.time.Instant;

import com.parcelflow.dispatch.entity.PartnerVerificationStatus;

public record PartnerProfileResponse(
        long identityUserId,
        String displayName,
        PartnerVerificationStatus verificationStatus,
        boolean active,
        Long verifiedByUserId,
        Instant verifiedAt,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt) {
}
