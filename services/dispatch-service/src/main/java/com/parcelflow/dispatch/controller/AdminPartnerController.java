package com.parcelflow.dispatch.controller;

import java.util.List;

import com.parcelflow.dispatch.dto.PartnerProfileResponse;
import com.parcelflow.dispatch.dto.PartnerRejectionRequest;
import com.parcelflow.dispatch.dto.RegisterPartnerRequest;
import com.parcelflow.dispatch.security.JwtUserId;
import com.parcelflow.dispatch.service.PartnerService;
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
@RequestMapping("/api/admin/partners")
public class AdminPartnerController {

    private final PartnerService partnerService;

    public AdminPartnerController(PartnerService partnerService) {
        this.partnerService = partnerService;
    }

    @PostMapping
    public ResponseEntity<PartnerProfileResponse> register(
            @Valid @RequestBody RegisterPartnerRequest request,
            @AuthenticationPrincipal Jwt adminJwt) {
        PartnerProfileResponse response = partnerService.register(request.identityUserId(), adminJwt);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<PartnerProfileResponse> list() {
        return partnerService.list();
    }

    @PostMapping("/{userId}/verify")
    public PartnerProfileResponse verify(
            @PathVariable long userId,
            @AuthenticationPrincipal Jwt adminJwt) {
        return partnerService.verify(userId, JwtUserId.from(adminJwt));
    }

    @PostMapping("/{userId}/reject")
    public PartnerProfileResponse reject(
            @PathVariable long userId,
            @Valid @RequestBody PartnerRejectionRequest request) {
        return partnerService.reject(userId, request.reason());
    }

    @PostMapping("/{userId}/deactivate")
    public PartnerProfileResponse deactivate(@PathVariable long userId) {
        return partnerService.deactivate(userId);
    }

    @PostMapping("/{userId}/activate")
    public PartnerProfileResponse activate(@PathVariable long userId) {
        return partnerService.activate(userId);
    }
}
