package com.parcelflow.shipment.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.parcelflow.shipment.dto.CreateShipmentRequest;
import com.parcelflow.shipment.dto.ShipmentResponse;
import com.parcelflow.shipment.entity.Shipment;
import com.parcelflow.shipment.exception.InvalidIdentityTokenException;
import com.parcelflow.shipment.exception.ShipmentNotFoundException;
import com.parcelflow.shipment.repository.ShipmentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShipmentService {

    private final ShipmentRepository shipmentRepository;

    public ShipmentService(ShipmentRepository shipmentRepository) {
        this.shipmentRepository = shipmentRepository;
    }

    @Transactional
    public ShipmentResponse createForCustomer(CreateShipmentRequest request, Jwt jwt) {
        long customerId = customerIdFrom(jwt);
        Shipment shipment = new Shipment(
                newTrackingNumber(),
                customerId,
                request.recipientFullName().trim(),
                request.recipientPhoneNumber().trim(),
                request.pickupAddress().trim(),
                request.deliveryAddress().trim(),
                request.packageDescription().trim(),
                request.packageWeightKg());
        return toResponse(shipmentRepository.saveAndFlush(shipment));
    }

    @Transactional(readOnly = true)
    public List<ShipmentResponse> listForCustomer(Jwt jwt) {
        long customerId = customerIdFrom(jwt);
        return shipmentRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId).stream()
                .map(ShipmentService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ShipmentResponse getForCustomer(long shipmentId, Jwt jwt) {
        long customerId = customerIdFrom(jwt);
        return shipmentRepository.findByIdAndCustomerId(shipmentId, customerId)
                .map(ShipmentService::toResponse)
                .orElseThrow(ShipmentNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public List<ShipmentResponse> listAll() {
        return shipmentRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(ShipmentService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ShipmentResponse getById(long shipmentId) {
        return shipmentRepository.findById(shipmentId)
                .map(ShipmentService::toResponse)
                .orElseThrow(ShipmentNotFoundException::new);
    }

    private static long customerIdFrom(Jwt jwt) {
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new InvalidIdentityTokenException();
        }
        Object claim = jwt.getClaims().get("uid");
        if (!(claim instanceof Number number)) {
            throw new InvalidIdentityTokenException();
        }
        try {
            long customerId = new BigDecimal(number.toString()).longValueExact();
            if (customerId > 0) {
                return customerId;
            }
        } catch (NumberFormatException | ArithmeticException exception) {
            throw new InvalidIdentityTokenException();
        }
        throw new InvalidIdentityTokenException();
    }

    private static String newTrackingNumber() {
        return "PF" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
    }

    private static ShipmentResponse toResponse(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getId(),
                shipment.getTrackingNumber(),
                shipment.getCustomerId(),
                shipment.getRecipientFullName(),
                shipment.getRecipientPhoneNumber(),
                shipment.getPickupAddress(),
                shipment.getDeliveryAddress(),
                shipment.getPackageDescription(),
                shipment.getPackageWeightKg(),
                shipment.getBookingStatus(),
                shipment.getCreatedAt(),
                shipment.getUpdatedAt());
    }
}
