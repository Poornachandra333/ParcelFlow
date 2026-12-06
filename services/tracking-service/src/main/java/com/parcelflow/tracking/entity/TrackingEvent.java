package com.parcelflow.tracking.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "tracking_events", indexes = {
        @Index(name = "idx_tracking_shipment_time", columnList = "shipment_id,event_at,id")
})
public class TrackingEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false)
    private long shipmentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private TrackingStatus status;

    @Column(name = "actor_user_id", nullable = false)
    private long actorUserId;

    @Column(name = "event_description", nullable = false, length = 500)
    private String description;

    @Column(name = "location_label", length = 200)
    private String locationLabel;

    @Column(precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "event_at", nullable = false)
    private Instant eventAt;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected TrackingEvent() {
    }

    public TrackingEvent(
            long shipmentId,
            TrackingStatus status,
            long actorUserId,
            String description,
            String locationLabel,
            BigDecimal latitude,
            BigDecimal longitude,
            Instant eventAt) {
        this.shipmentId = shipmentId;
        this.status = status;
        this.actorUserId = actorUserId;
        this.description = description;
        this.locationLabel = locationLabel;
        this.latitude = latitude;
        this.longitude = longitude;
        this.eventAt = eventAt;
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

    public TrackingStatus getStatus() {
        return status;
    }

    public long getActorUserId() {
        return actorUserId;
    }

    public String getDescription() {
        return description;
    }

    public String getLocationLabel() {
        return locationLabel;
    }

    public BigDecimal getLatitude() {
        return latitude;
    }

    public BigDecimal getLongitude() {
        return longitude;
    }

    public Instant getEventAt() {
        return eventAt;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
