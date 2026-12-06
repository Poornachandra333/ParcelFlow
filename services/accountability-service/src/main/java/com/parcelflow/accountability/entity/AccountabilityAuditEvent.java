package com.parcelflow.accountability.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "accountability_audit_events")
public class AccountabilityAuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_id", nullable = false)
    private long shipmentId;

    @Column(name = "actor_user_id", nullable = false)
    private long actorUserId;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(length = 500)
    private String details;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected AccountabilityAuditEvent() {
    }

    public AccountabilityAuditEvent(long shipmentId, long actorUserId, String eventType, String details) {
        this.shipmentId = shipmentId;
        this.actorUserId = actorUserId;
        this.eventType = eventType;
        this.details = details;
    }

    @PrePersist
    void onCreate() {
        occurredAt = Instant.now();
    }
}
