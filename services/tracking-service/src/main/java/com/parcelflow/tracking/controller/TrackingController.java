package com.parcelflow.tracking.controller;

import java.util.List;

import com.parcelflow.tracking.dto.CreateTrackingEventRequest;
import com.parcelflow.tracking.dto.TrackingEventResponse;
import com.parcelflow.tracking.service.TrackingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tracking/shipments")
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @GetMapping("/{shipmentId}")
    public List<TrackingEventResponse> getTimeline(
            @PathVariable long shipmentId,
            @AuthenticationPrincipal Jwt jwt) {
        return trackingService.getTimeline(shipmentId, jwt);
    }

    @PostMapping("/{shipmentId}/events")
    @ResponseStatus(HttpStatus.CREATED)
    public TrackingEventResponse addEvent(
            @PathVariable long shipmentId,
            @Valid @RequestBody CreateTrackingEventRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return trackingService.addEvent(shipmentId, request, jwt);
    }
}
