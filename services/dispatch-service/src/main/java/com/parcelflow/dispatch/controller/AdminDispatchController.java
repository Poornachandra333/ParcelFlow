package com.parcelflow.dispatch.controller;

import java.util.List;

import com.parcelflow.dispatch.dto.AssignmentHistoryResponse;
import com.parcelflow.dispatch.dto.AssignPartnerRequest;
import com.parcelflow.dispatch.dto.CancelDispatchRequest;
import com.parcelflow.dispatch.dto.DispatchResponse;
import com.parcelflow.dispatch.dto.ReassignPartnerRequest;
import com.parcelflow.dispatch.service.DispatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dispatch")
public class AdminDispatchController {

    private final DispatchService dispatchService;

    public AdminDispatchController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @PostMapping("/{shipmentId}/assign")
    public ResponseEntity<DispatchResponse> assign(
            @PathVariable long shipmentId,
            @Valid @RequestBody AssignPartnerRequest request,
            @AuthenticationPrincipal Jwt adminJwt) {
        DispatchResponse response = dispatchService.assign(shipmentId, request.partnerUserId(), adminJwt);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{shipmentId}/reassign")
    public DispatchResponse reassign(
            @PathVariable long shipmentId,
            @Valid @RequestBody ReassignPartnerRequest request,
            @AuthenticationPrincipal Jwt adminJwt) {
        return dispatchService.reassign(
                shipmentId, request.partnerUserId(), request.reason(), adminJwt);
    }

    @PostMapping("/{shipmentId}/cancel")
    public DispatchResponse cancel(
            @PathVariable long shipmentId,
            @Valid @RequestBody CancelDispatchRequest request) {
        return dispatchService.cancel(shipmentId, request.reason());
    }

    @GetMapping
    public List<DispatchResponse> list() {
        return dispatchService.listDispatches();
    }

    @GetMapping("/{shipmentId}")
    public DispatchResponse get(@PathVariable long shipmentId) {
        return dispatchService.getDispatch(shipmentId);
    }

    @GetMapping("/{shipmentId}/history")
    public List<AssignmentHistoryResponse> history(@PathVariable long shipmentId) {
        return dispatchService.history(shipmentId);
    }
}
