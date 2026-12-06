package com.parcelflow.notification.controller;

import com.parcelflow.notification.dto.CreateAdminNotificationRequest;
import com.parcelflow.notification.dto.CreateNotificationRequest;
import com.parcelflow.notification.dto.CreateShipmentUpdateNotificationRequest;
import com.parcelflow.notification.dto.NotificationResponse;
import com.parcelflow.notification.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping("/notifications")
    public Page<NotificationResponse> listForUser(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.listForUser(jwt, page, size);
    }

    @PostMapping("/notifications")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse createForUser(
            @Valid @RequestBody CreateNotificationRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.createForUser(request, jwt);
    }

    @PostMapping("/notifications/shipment-updates")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse createShipmentUpdate(
            @Valid @RequestBody CreateShipmentUpdateNotificationRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.createShipmentUpdate(request, jwt);
    }

    @PatchMapping("/notifications/{id}/read")
    public NotificationResponse markRead(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.markRead(id, jwt);
    }

    @GetMapping("/admin/notifications")
    public Page<NotificationResponse> listAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return notificationService.listAll(page, size);
    }

    @PostMapping("/admin/notifications")
    @ResponseStatus(HttpStatus.CREATED)
    public NotificationResponse createForRecipient(
            @Valid @RequestBody CreateAdminNotificationRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.createForRecipient(request, jwt);
    }

    @PatchMapping("/admin/notifications/{id}/read")
    public NotificationResponse markReadAsAdmin(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt jwt) {
        return notificationService.markReadAsAdmin(id, jwt);
    }
}
