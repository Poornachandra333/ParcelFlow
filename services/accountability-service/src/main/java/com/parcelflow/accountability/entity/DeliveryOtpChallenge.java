package com.parcelflow.accountability.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "delivery_otp_challenges", uniqueConstraints = {
        @UniqueConstraint(name = "uk_delivery_otp_shipment", columnNames = "shipment_id")
})
public class DeliveryOtpChallenge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false)
    private long shipmentId;

    @Column(name = "customer_user_id", nullable = false)
    private long customerUserId;

    @Column(name = "code_hash", nullable = false, length = 100)
    private String codeHash;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "verified_by_partner_id")
    private Long verifiedByPartnerId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected DeliveryOtpChallenge() {
    }

    public DeliveryOtpChallenge(long shipmentId, long customerUserId, String codeHash, Instant expiresAt) {
        this.shipmentId = shipmentId;
        this.customerUserId = customerUserId;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.attemptCount = 0;
    }

    public void renew(long customerUserId, String newCodeHash, Instant newExpiresAt) {
        this.customerUserId = customerUserId;
        this.codeHash = newCodeHash;
        this.expiresAt = newExpiresAt;
        this.attemptCount = 0;
        this.verifiedAt = null;
        this.verifiedByPartnerId = null;
    }

    public void incrementAttemptCount() {
        attemptCount++;
    }

    public void verify(long partnerUserId, Instant now) {
        verifiedByPartnerId = partnerUserId;
        verifiedAt = now;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public long getShipmentId() {
        return shipmentId;
    }

    public long getCustomerUserId() {
        return customerUserId;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public Long getVerifiedByPartnerId() {
        return verifiedByPartnerId;
    }
}
