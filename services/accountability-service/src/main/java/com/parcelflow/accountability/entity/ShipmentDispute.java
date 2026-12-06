package com.parcelflow.accountability.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "shipment_disputes")
public class ShipmentDispute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false)
    private long shipmentId;

    @Column(name = "customer_user_id", nullable = false)
    private long customerUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private DisputeCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DisputeStatus status;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;

    @Column(name = "resolved_by_user_id")
    private Long resolvedByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected ShipmentDispute() {
    }

    public ShipmentDispute(long shipmentId, long customerUserId, DisputeCategory category, String description) {
        this.shipmentId = shipmentId;
        this.customerUserId = customerUserId;
        this.category = category;
        this.description = description.trim();
        this.status = DisputeStatus.OPEN;
    }

    public void updateStatus(DisputeStatus status, String resolutionNote, long adminUserId) {
        this.status = status;
        this.resolutionNote = resolutionNote == null ? null : resolutionNote.trim();
        this.resolvedByUserId = adminUserId;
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

    public Long getId() {
        return id;
    }

    public long getShipmentId() {
        return shipmentId;
    }

    public long getCustomerUserId() {
        return customerUserId;
    }

    public DisputeCategory getCategory() {
        return category;
    }

    public DisputeStatus getStatus() {
        return status;
    }

    public String getDescription() {
        return description;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public Long getResolvedByUserId() {
        return resolvedByUserId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
