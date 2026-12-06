package com.parcelflow.accountability.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "delivery_proofs", uniqueConstraints = {
        @UniqueConstraint(name = "uk_delivery_proof_shipment", columnNames = "shipment_id")
})
public class DeliveryProof {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false)
    private long shipmentId;

    @Column(name = "partner_user_id", nullable = false)
    private long partnerUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "proof_type", nullable = false, length = 40)
    private DeliveryProofType proofType;

    @Column(name = "recipient_name", length = 150)
    private String recipientName;

    @Column(length = 500)
    private String notes;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected DeliveryProof() {
    }

    public DeliveryProof(
            long shipmentId,
            long partnerUserId,
            DeliveryProofType proofType,
            String recipientName,
            String notes,
            BigDecimal latitude,
            BigDecimal longitude) {
        this.shipmentId = shipmentId;
        this.partnerUserId = partnerUserId;
        this.proofType = proofType;
        this.recipientName = recipientName;
        this.notes = notes;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    @PrePersist
    void onCreate() {
        recordedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public long getShipmentId() {
        return shipmentId;
    }

    public long getPartnerUserId() {
        return partnerUserId;
    }

    public DeliveryProofType getProofType() {
        return proofType;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getNotes() {
        return notes;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
