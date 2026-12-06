package com.parcelflow.tracking.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.parcelflow.tracking.client.AccountabilityServiceClient;
import com.parcelflow.tracking.client.DispatchServiceClient;
import com.parcelflow.tracking.client.ShipmentServiceClient;
import com.parcelflow.tracking.dto.CreateTrackingEventRequest;
import com.parcelflow.tracking.dto.PartnerAssignmentResponse;
import com.parcelflow.tracking.dto.ShipmentSnapshot;
import com.parcelflow.tracking.dto.TrackingEventResponse;
import com.parcelflow.tracking.entity.TrackingEvent;
import com.parcelflow.tracking.entity.TrackingStatus;
import com.parcelflow.tracking.exception.TrackingConflictException;
import com.parcelflow.tracking.exception.TrackingNotFoundException;
import com.parcelflow.tracking.repository.TrackingEventRepository;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrackingService {

    private static final Set<String> ACTIVE_ASSIGNMENT_STATUSES = Set.of("ASSIGNED", "ACCEPTED");
    private static final Set<String> ACTIVE_DISPATCH_STATUSES = Set.of("ASSIGNED", "ACCEPTED");

    private final TrackingEventRepository eventRepository;
    private final ShipmentServiceClient shipmentServiceClient;
    private final DispatchServiceClient dispatchServiceClient;
    private final AccountabilityServiceClient accountabilityServiceClient;

    public TrackingService(
            TrackingEventRepository eventRepository,
            ShipmentServiceClient shipmentServiceClient,
            DispatchServiceClient dispatchServiceClient,
            AccountabilityServiceClient accountabilityServiceClient) {
        this.eventRepository = eventRepository;
        this.shipmentServiceClient = shipmentServiceClient;
        this.dispatchServiceClient = dispatchServiceClient;
        this.accountabilityServiceClient = accountabilityServiceClient;
    }

    @Transactional(readOnly = true)
    public List<TrackingEventResponse> getTimeline(long shipmentId, Jwt jwt) {
        String role = role(jwt);
        List<TrackingEventResponse> timeline = eventRepository
                .findAllByShipmentIdOrderByEventAtAscIdAsc(shipmentId).stream()
                .map(TrackingService::toResponse)
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);

        if ("CUSTOMER".equals(role) || "ADMIN".equals(role)) {
            ShipmentSnapshot shipment = "CUSTOMER".equals(role)
                    ? shipmentServiceClient.getCustomerShipment(shipmentId, jwt.getTokenValue())
                    : shipmentServiceClient.getAdminShipment(shipmentId, jwt.getTokenValue());
            if (timeline.stream().noneMatch(event -> event.status() == TrackingStatus.CREATED)) {
                timeline.add(new TrackingEventResponse(
                        null,
                        shipment.id(),
                        TrackingStatus.CREATED,
                        shipment.customerId(),
                        "Shipment created",
                        null,
                        null,
                        null,
                        shipment.createdAt(),
                        shipment.createdAt()));
            }
        } else if ("DELIVERY_PARTNER".equals(role)) {
            requireCurrentAssignment(shipmentId, jwt);
        }

        timeline.sort((left, right) -> {
            int timeOrder = left.eventAt().compareTo(right.eventAt());
            if (timeOrder != 0) {
                return timeOrder;
            }
            return Long.compare(left.id() == null ? 0 : left.id(), right.id() == null ? 0 : right.id());
        });
        return List.copyOf(timeline);
    }

    @Transactional
    public TrackingEventResponse addEvent(long shipmentId, CreateTrackingEventRequest request, Jwt jwt) {
        if (!"DELIVERY_PARTNER".equals(role(jwt))) {
            throw new TrackingConflictException("Only the assigned delivery partner can update tracking");
        }
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new IllegalArgumentException("latitude and longitude must be supplied together");
        }
        PartnerAssignmentResponse assignment = requireCurrentAssignment(shipmentId, jwt);
        TrackingStatus nextStatus = request.status();
        if (nextStatus == TrackingStatus.CREATED || nextStatus == TrackingStatus.ASSIGNED) {
            throw new IllegalArgumentException("Tracking status cannot be set by a delivery partner");
        }
        if (nextStatus == TrackingStatus.DELIVERED
                && !accountabilityServiceClient.isDeliveryOtpVerified(shipmentId, jwt.getTokenValue())) {
            throw new TrackingConflictException("A verified delivery OTP is required to complete delivery");
        }

        TrackingStatus currentStatus = eventRepository
                .findFirstByShipmentIdOrderByEventAtDescIdDesc(shipmentId)
                .map(TrackingEvent::getStatus)
                .orElse(TrackingStatus.ASSIGNED);
        if (!isValidTransition(currentStatus, nextStatus)) {
            throw new TrackingConflictException(
                    "Tracking status cannot change from " + currentStatus + " to " + nextStatus);
        }

        if (eventRepository.findAllByShipmentIdOrderByEventAtAscIdAsc(shipmentId).isEmpty()) {
            eventRepository.save(new TrackingEvent(
                    shipmentId,
                    TrackingStatus.ASSIGNED,
                    assignment.assignedByUserId(),
                    "Shipment assigned to delivery partner",
                    null,
                    null,
                    null,
                    assignment.assignedAt()));
        }

        String description = request.description() == null || request.description().isBlank()
                ? defaultDescription(nextStatus)
                : request.description().trim();
        TrackingEvent saved = eventRepository.save(new TrackingEvent(
                shipmentId,
                nextStatus,
                userId(jwt),
                description,
                request.locationLabel() == null ? null : request.locationLabel().trim(),
                request.latitude(),
                request.longitude(),
                Instant.now()));
        return toResponse(saved);
    }

    private PartnerAssignmentResponse requireCurrentAssignment(long shipmentId, Jwt jwt) {
        return dispatchServiceClient.getPartnerAssignments(jwt.getTokenValue()).stream()
                .filter(assignment -> assignment.shipmentId() == shipmentId)
                .filter(assignment -> ACTIVE_ASSIGNMENT_STATUSES.contains(assignment.assignmentStatus()))
                .filter(assignment -> ACTIVE_DISPATCH_STATUSES.contains(assignment.dispatchStatus()))
                .findFirst()
                .orElseThrow(() -> new TrackingNotFoundException("Active shipment assignment was not found"));
    }

    private static boolean isValidTransition(TrackingStatus current, TrackingStatus next) {
        return switch (current) {
            case ASSIGNED -> next == TrackingStatus.PICKED_UP;
            case PICKED_UP -> next == TrackingStatus.IN_TRANSIT;
            case IN_TRANSIT -> next == TrackingStatus.OUT_FOR_DELIVERY || next == TrackingStatus.RETURNED;
            case OUT_FOR_DELIVERY -> next == TrackingStatus.DELIVERED || next == TrackingStatus.DELIVERY_FAILED;
            case DELIVERY_FAILED -> next == TrackingStatus.OUT_FOR_DELIVERY || next == TrackingStatus.RETURNED;
            case CREATED, DELIVERED, RETURNED -> false;
        };
    }

    private static String role(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null) {
            throw new TrackingConflictException("JWT does not contain an authorized role");
        }
        return roles.stream()
                .filter(role -> role.equals("CUSTOMER") || role.equals("ADMIN") || role.equals("DELIVERY_PARTNER"))
                .findFirst()
                .orElseThrow(() -> new TrackingConflictException("JWT does not contain an authorized role"));
    }

    private static long userId(Jwt jwt) {
        Object value = jwt.getClaim("uid");
        if (value instanceof Number number && number.longValue() > 0) {
            return number.longValue();
        }
        throw new TrackingConflictException("JWT does not contain a valid user ID");
    }

    private static String defaultDescription(TrackingStatus status) {
        return status.name().toLowerCase().replace('_', ' ');
    }

    private static TrackingEventResponse toResponse(TrackingEvent event) {
        return new TrackingEventResponse(
                event.getId(),
                event.getShipmentId(),
                event.getStatus(),
                event.getActorUserId(),
                event.getDescription(),
                event.getLocationLabel(),
                event.getLatitude(),
                event.getLongitude(),
                event.getEventAt(),
                event.getRecordedAt());
    }
}
