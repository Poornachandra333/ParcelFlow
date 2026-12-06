package com.parcelflow.shipment.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "shipments")
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_number", nullable = false, unique = true, length = 34)
    private String trackingNumber;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "recipient_full_name", nullable = false, length = 120)
    private String recipientFullName;

    @Column(name = "recipient_phone_number", nullable = false, length = 32)
    private String recipientPhoneNumber;

    @Column(name = "pickup_address", nullable = false, length = 500)
    private String pickupAddress;

    @Column(name = "delivery_address", nullable = false, length = 500)
    private String deliveryAddress;

    @Column(name = "package_description", nullable = false, length = 500)
    private String packageDescription;

    @Column(name = "package_weight_kg", nullable = false, precision = 8, scale = 3)
    private BigDecimal packageWeightKg;

    @Enumerated(EnumType.STRING)
    @Column(name = "booking_status", nullable = false, length = 16)
    private BookingStatus bookingStatus;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Shipment() {
    }

    public Shipment(
            String trackingNumber,
            long customerId,
            String recipientFullName,
            String recipientPhoneNumber,
            String pickupAddress,
            String deliveryAddress,
            String packageDescription,
            BigDecimal packageWeightKg) {
        this.trackingNumber = trackingNumber;
        this.customerId = customerId;
        this.recipientFullName = recipientFullName;
        this.recipientPhoneNumber = recipientPhoneNumber;
        this.pickupAddress = pickupAddress;
        this.deliveryAddress = deliveryAddress;
        this.packageDescription = packageDescription;
        this.packageWeightKg = packageWeightKg;
        this.bookingStatus = BookingStatus.CREATED;
    }

    public Long getId() {
        return id;
    }

    public String getTrackingNumber() {
        return trackingNumber;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getRecipientFullName() {
        return recipientFullName;
    }

    public String getRecipientPhoneNumber() {
        return recipientPhoneNumber;
    }

    public String getPickupAddress() {
        return pickupAddress;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public String getPackageDescription() {
        return packageDescription;
    }

    public BigDecimal getPackageWeightKg() {
        return packageWeightKg;
    }

    public BookingStatus getBookingStatus() {
        return bookingStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
