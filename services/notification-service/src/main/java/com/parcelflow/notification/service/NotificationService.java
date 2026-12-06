package com.parcelflow.notification.service;

import com.parcelflow.notification.client.IdentityServiceClient;
import com.parcelflow.notification.client.DispatchServiceClient;
import com.parcelflow.notification.client.TrackingServiceClient;
import com.parcelflow.notification.dto.CreateAdminNotificationRequest;
import com.parcelflow.notification.dto.CreateNotificationRequest;
import com.parcelflow.notification.dto.CreateShipmentUpdateNotificationRequest;
import com.parcelflow.notification.dto.NotificationResponse;
import com.parcelflow.notification.dto.PartnerAssignmentSummary;
import com.parcelflow.notification.dto.TrackingEventSummary;
import com.parcelflow.notification.entity.NotificationType;
import com.parcelflow.notification.entity.UserNotification;
import com.parcelflow.notification.exception.NotificationConflictException;
import com.parcelflow.notification.exception.NotificationNotFoundException;
import com.parcelflow.notification.repository.UserNotificationRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final UserNotificationRepository notificationRepository;
    private final IdentityServiceClient identityServiceClient;
    private final DispatchServiceClient dispatchServiceClient;
    private final TrackingServiceClient trackingServiceClient;

    public NotificationService(
            UserNotificationRepository notificationRepository,
            IdentityServiceClient identityServiceClient,
            DispatchServiceClient dispatchServiceClient,
            TrackingServiceClient trackingServiceClient) {
        this.notificationRepository = notificationRepository;
        this.identityServiceClient = identityServiceClient;
        this.dispatchServiceClient = dispatchServiceClient;
        this.trackingServiceClient = trackingServiceClient;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listForUser(Jwt jwt, int page, int size) {
        long userId = userId(jwt);
        return notificationRepository.findAllByRecipientUserIdOrderByCreatedAtDescIdDesc(
                        userId, PageRequest.of(page, size))
                .map(NotificationService::toResponse);
    }

    @Transactional
    public NotificationResponse createForUser(CreateNotificationRequest request, Jwt jwt) {
        long userId = userId(jwt);
        validateResource(request.resourceType(), request.resourceId());
        UserNotification notification = notificationRepository.save(new UserNotification(
                userId,
                userId,
                request.type(),
                request.title(),
                request.message(),
                clean(request.resourceType()),
                request.resourceId(),
                null));
        return toResponse(notification);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> listAll(int page, int size) {
        return notificationRepository.findAllByOrderByCreatedAtDescIdDesc(PageRequest.of(page, size))
                .map(NotificationService::toResponse);
    }

    @Transactional
    public NotificationResponse createForRecipient(CreateAdminNotificationRequest request, Jwt adminJwt) {
        requireAdmin(adminJwt);
        validateResource(request.resourceType(), request.resourceId());
        long adminId = userId(adminJwt);
        identityServiceClient.getUser(request.recipientUserId(), adminJwt.getTokenValue());
        UserNotification notification = notificationRepository.save(new UserNotification(
                request.recipientUserId(),
                adminId,
                request.type(),
                request.title(),
                request.message(),
                clean(request.resourceType()),
                request.resourceId(),
                null));
        return toResponse(notification);
    }

    @Transactional
    public NotificationResponse createShipmentUpdate(
            CreateShipmentUpdateNotificationRequest request,
            Jwt partnerJwt) {
        requirePartner(partnerJwt);
        long partnerId = userId(partnerJwt);
        PartnerAssignmentSummary assignment =
                dispatchServiceClient.getCurrentAssignment(request.shipmentId(), partnerJwt.getTokenValue());
        if (assignment == null || assignment.shipment() == null
                || assignment.shipment().customerId() == null
                || assignment.shipment().customerId() <= 0) {
            throw new NotificationNotFoundException("Active shipment assignment was not found");
        }

        TrackingEventSummary latestEvent = trackingServiceClient.getTimeline(
                        request.shipmentId(), partnerJwt.getTokenValue()).stream()
                .max((left, right) -> {
                    int timeOrder = left.eventAt().compareTo(right.eventAt());
                    return timeOrder != 0 ? timeOrder : Long.compare(left.id(), right.id());
                })
                .filter(event -> event.actorUserId() == partnerId)
                .orElseThrow(() -> new NotificationConflictException(
                        "A new tracking event from the assigned partner is required"));
        long customerId = assignment.shipment().customerId();
        if (notificationRepository.existsByRecipientUserIdAndSourceEventId(customerId, latestEvent.id())) {
            throw new NotificationConflictException("This tracking update has already been sent");
        }
        String status = latestEvent.status().replace('_', ' ').toLowerCase();
        NotificationType type = "DELIVERED".equals(latestEvent.status())
                || "DELIVERY_FAILED".equals(latestEvent.status())
                ? NotificationType.DELIVERY_UPDATE
                : NotificationType.SHIPMENT_STATUS;
        UserNotification notification = notificationRepository.save(new UserNotification(
                customerId,
                partnerId,
                type,
                "Shipment update",
                "Shipment " + assignment.shipment().trackingNumber() + " is now " + status + ".",
                "SHIPMENT",
                request.shipmentId(),
                latestEvent.id()));
        return toResponse(notification);
    }

    @Transactional
    public NotificationResponse markRead(long notificationId, Jwt jwt) {
        UserNotification notification = notificationRepository
                .findByIdAndRecipientUserId(notificationId, userId(jwt))
                .orElseThrow(() -> new NotificationNotFoundException("Notification was not found"));
        notification.markRead(Instant.now());
        return toResponse(notification);
    }

    @Transactional
    public NotificationResponse markReadAsAdmin(long notificationId, Jwt jwt) {
        requireAdmin(jwt);
        UserNotification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException("Notification was not found"));
        notification.markRead(Instant.now());
        return toResponse(notification);
    }

    private static void validateResource(String resourceType, Long resourceId) {
        if ((resourceType == null) != (resourceId == null)) {
            throw new IllegalArgumentException("resourceType and resourceId must be supplied together");
        }
    }

    private static void requireAdmin(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null || !roles.contains("ADMIN")) {
            throw new NotificationConflictException("Only administrators can create notifications for other users");
        }
    }

    private static void requirePartner(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null || !roles.contains("DELIVERY_PARTNER")) {
            throw new NotificationConflictException("Only a delivery partner can report shipment updates");
        }
    }

    private static long userId(Jwt jwt) {
        Object value = jwt.getClaim("uid");
        if (value instanceof Number number && number.longValue() > 0) {
            return number.longValue();
        }
        throw new NotificationConflictException("JWT does not contain a valid user ID");
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static NotificationResponse toResponse(UserNotification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getRecipientUserId(),
                notification.getCreatedByUserId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getResourceType(),
                notification.getResourceId(),
                notification.getSourceEventId(),
                notification.getCreatedAt(),
                notification.getReadAt());
    }
}
