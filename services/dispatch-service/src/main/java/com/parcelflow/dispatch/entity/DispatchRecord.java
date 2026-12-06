package com.parcelflow.dispatch.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "dispatch_records")
public class DispatchRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false, unique = true)
    private Long shipmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DispatchStatus status;

    @Column(name = "current_partner_id")
    private Long currentPartnerId;

    @Column(name = "last_change_reason", length = 500)
    private String lastChangeReason;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected DispatchRecord() {
    }

    public DispatchRecord(long shipmentId) {
        this.shipmentId = shipmentId;
        this.status = DispatchStatus.UNASSIGNED;
    }

    public void assignTo(long partnerUserId) {
        currentPartnerId = partnerUserId;
        status = DispatchStatus.ASSIGNED;
        lastChangeReason = null;
    }

    public void reassignTo(long partnerUserId, String reason) {
        currentPartnerId = partnerUserId;
        status = DispatchStatus.ASSIGNED;
        lastChangeReason = reason.trim();
    }

    public void accept() {
        status = DispatchStatus.ACCEPTED;
    }

    public void requireReassignment() {
        currentPartnerId = null;
        status = DispatchStatus.REASSIGNMENT_REQUIRED;
    }

    public void cancel(String reason) {
        currentPartnerId = null;
        status = DispatchStatus.CANCELLED;
        lastChangeReason = reason.trim();
    }

    public Long getId() {
        return id;
    }

    public Long getShipmentId() {
        return shipmentId;
    }

    public DispatchStatus getStatus() {
        return status;
    }

    public Long getCurrentPartnerId() {
        return currentPartnerId;
    }

    public String getLastChangeReason() {
        return lastChangeReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
