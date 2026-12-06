package com.parcelflow.dispatch.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "delivery_partner_profiles")
public class PartnerProfile {

    @Id
    @Column(name = "identity_user_id")
    private Long identityUserId;

    @Column(name = "display_name", nullable = false, length = 120)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false, length = 16)
    private PartnerVerificationStatus verificationStatus;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "verified_by_user_id")
    private Long verifiedByUserId;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected PartnerProfile() {
    }

    public PartnerProfile(long identityUserId, String displayName) {
        this.identityUserId = identityUserId;
        this.displayName = displayName;
        this.verificationStatus = PartnerVerificationStatus.PENDING;
        this.active = true;
    }

    public void verify(long adminUserId) {
        verificationStatus = PartnerVerificationStatus.VERIFIED;
        verifiedByUserId = adminUserId;
        verifiedAt = Instant.now();
        rejectionReason = null;
    }

    public void reject(String reason) {
        verificationStatus = PartnerVerificationStatus.REJECTED;
        verifiedByUserId = null;
        verifiedAt = null;
        rejectionReason = reason.trim();
    }

    public void deactivate() {
        active = false;
    }

    public void activate() {
        active = true;
    }

    public Long getIdentityUserId() {
        return identityUserId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public PartnerVerificationStatus getVerificationStatus() {
        return verificationStatus;
    }

    public boolean isActive() {
        return active;
    }

    public Long getVerifiedByUserId() {
        return verifiedByUserId;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
