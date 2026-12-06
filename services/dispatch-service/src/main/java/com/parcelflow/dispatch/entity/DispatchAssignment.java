package com.parcelflow.dispatch.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "dispatch_assignments")
public class DispatchAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dispatch_id", nullable = false)
    private DispatchRecord dispatchRecord;

    @Column(name = "partner_user_id", nullable = false)
    private Long partnerUserId;

    @Column(name = "assigned_by_user_id", nullable = false)
    private Long assignedByUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AssignmentStatus status;

    @Column(length = 500)
    private String reason;

    @CreationTimestamp
    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private Long version;

    protected DispatchAssignment() {
    }

    public DispatchAssignment(DispatchRecord dispatchRecord, long partnerUserId, long assignedByUserId) {
        this.dispatchRecord = dispatchRecord;
        this.partnerUserId = partnerUserId;
        this.assignedByUserId = assignedByUserId;
        this.status = AssignmentStatus.ASSIGNED;
    }

    public void accept() {
        status = AssignmentStatus.ACCEPTED;
        reason = null;
    }

    public void reject(String rejectionReason) {
        status = AssignmentStatus.REJECTED;
        reason = rejectionReason.trim();
    }

    public void supersede(String reassignmentReason) {
        status = AssignmentStatus.SUPERSEDED;
        reason = reassignmentReason.trim();
    }

    public void cancel(String cancellationReason) {
        status = AssignmentStatus.CANCELLED;
        reason = cancellationReason.trim();
    }

    public Long getId() {
        return id;
    }

    public DispatchRecord getDispatchRecord() {
        return dispatchRecord;
    }

    public Long getPartnerUserId() {
        return partnerUserId;
    }

    public Long getAssignedByUserId() {
        return assignedByUserId;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
