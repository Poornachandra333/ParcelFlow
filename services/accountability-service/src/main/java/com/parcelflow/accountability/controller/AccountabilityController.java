package com.parcelflow.accountability.controller;

import com.parcelflow.accountability.dto.DeliveryOtpVerificationResponse;
import com.parcelflow.accountability.dto.DeliveryProofResponse;
import com.parcelflow.accountability.dto.DisputeResponse;
import com.parcelflow.accountability.dto.IssueDeliveryOtpResponse;
import com.parcelflow.accountability.dto.OpenDisputeRequest;
import com.parcelflow.accountability.dto.SubmitDeliveryProofRequest;
import com.parcelflow.accountability.dto.UpdateDisputeRequest;
import com.parcelflow.accountability.dto.VerifyDeliveryOtpRequest;
import com.parcelflow.accountability.service.AccountabilityService;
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
@RequestMapping("/api/accountability")
public class AccountabilityController {

    private final AccountabilityService accountabilityService;

    public AccountabilityController(AccountabilityService accountabilityService) {
        this.accountabilityService = accountabilityService;
    }

    @PostMapping("/shipments/{shipmentId}/delivery-otp")
    @ResponseStatus(HttpStatus.CREATED)
    public IssueDeliveryOtpResponse issueDeliveryOtp(
            @PathVariable long shipmentId,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.issueDeliveryOtp(shipmentId, jwt);
    }

    @PostMapping("/shipments/{shipmentId}/delivery-otp/verify")
    public DeliveryOtpVerificationResponse verifyDeliveryOtp(
            @PathVariable long shipmentId,
            @Valid @RequestBody VerifyDeliveryOtpRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.verifyDeliveryOtp(shipmentId, request, jwt);
    }

    @GetMapping("/shipments/{shipmentId}/delivery-otp/verified")
    public DeliveryOtpVerificationResponse getDeliveryOtpVerification(
            @PathVariable long shipmentId,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.getDeliveryOtpVerification(shipmentId, jwt);
    }

    @PostMapping("/shipments/{shipmentId}/proof")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryProofResponse submitDeliveryProof(
            @PathVariable long shipmentId,
            @Valid @RequestBody SubmitDeliveryProofRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.submitDeliveryProof(shipmentId, request, jwt);
    }

    @PostMapping("/shipments/{shipmentId}/disputes")
    @ResponseStatus(HttpStatus.CREATED)
    public DisputeResponse openDispute(
            @PathVariable long shipmentId,
            @Valid @RequestBody OpenDisputeRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.openDispute(shipmentId, request, jwt);
    }

    @GetMapping("/shipments/{shipmentId}/disputes")
    public Page<DisputeResponse> listCustomerDisputes(
            @PathVariable long shipmentId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.listCustomerDisputes(shipmentId, jwt, page, size);
    }

    @GetMapping("/disputes/mine")
    public Page<DisputeResponse> listMyDisputes(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.listMyDisputes(jwt, page, size);
    }

    @GetMapping("/disputes")
    public Page<DisputeResponse> listAllDisputes(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return accountabilityService.listAllDisputes(page, size);
    }

    @PatchMapping("/disputes/{disputeId}")
    public DisputeResponse updateDispute(
            @PathVariable long disputeId,
            @Valid @RequestBody UpdateDisputeRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return accountabilityService.updateDispute(disputeId, request, jwt);
    }
}
