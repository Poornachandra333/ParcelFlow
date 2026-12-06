package com.parcelflow.dispatch.controller;

import java.util.List;

import com.parcelflow.dispatch.dto.PartnerAssignmentResponse;
import com.parcelflow.dispatch.dto.RejectAssignmentRequest;
import com.parcelflow.dispatch.service.DispatchService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/partner/assignments")
public class PartnerAssignmentController {

    private final DispatchService dispatchService;

    public PartnerAssignmentController(DispatchService dispatchService) {
        this.dispatchService = dispatchService;
    }

    @GetMapping
    public List<PartnerAssignmentResponse> list(@AuthenticationPrincipal Jwt partnerJwt) {
        return dispatchService.partnerAssignments(partnerJwt);
    }

    @GetMapping("/{id}")
    public PartnerAssignmentResponse get(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt partnerJwt) {
        return dispatchService.partnerAssignment(id, partnerJwt);
    }

    @PostMapping("/{id}/accept")
    public PartnerAssignmentResponse accept(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt partnerJwt) {
        return dispatchService.accept(id, partnerJwt);
    }

    @PostMapping("/{id}/reject")
    public PartnerAssignmentResponse reject(
            @PathVariable long id,
            @Valid @RequestBody RejectAssignmentRequest request,
            @AuthenticationPrincipal Jwt partnerJwt) {
        return dispatchService.reject(id, request.reason(), partnerJwt);
    }
}
