package com.parcelflow.accountability.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.parcelflow.accountability.client.DispatchServiceClient;
import com.parcelflow.accountability.client.ShipmentServiceClient;
import com.parcelflow.accountability.dto.DeliveryOtpVerificationResponse;
import com.parcelflow.accountability.dto.DeliveryProofResponse;
import com.parcelflow.accountability.dto.DisputeResponse;
import com.parcelflow.accountability.dto.IssueDeliveryOtpResponse;
import com.parcelflow.accountability.dto.OpenDisputeRequest;
import com.parcelflow.accountability.dto.ShipmentSnapshot;
import com.parcelflow.accountability.dto.SubmitDeliveryProofRequest;
import com.parcelflow.accountability.dto.UpdateDisputeRequest;
import com.parcelflow.accountability.dto.VerifyDeliveryOtpRequest;
import com.parcelflow.accountability.entity.AccountabilityAuditEvent;
import com.parcelflow.accountability.entity.DeliveryOtpChallenge;
import com.parcelflow.accountability.entity.DeliveryProof;
import com.parcelflow.accountability.entity.DisputeStatus;
import com.parcelflow.accountability.entity.ShipmentDispute;
import com.parcelflow.accountability.exception.AccountabilityConflictException;
import com.parcelflow.accountability.exception.AccountabilityNotFoundException;
import com.parcelflow.accountability.exception.InvalidDeliveryOtpException;
import com.parcelflow.accountability.repository.AccountabilityAuditRepository;
import com.parcelflow.accountability.repository.DeliveryOtpRepository;
import com.parcelflow.accountability.repository.DeliveryProofRepository;
import com.parcelflow.accountability.repository.ShipmentDisputeRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountabilityService {

    private static final int OTP_LIFETIME_MINUTES = 15;
    private static final int MAX_OTP_ATTEMPTS = 5;

    private final DeliveryOtpRepository otpRepository;
    private final DeliveryProofRepository proofRepository;
    private final ShipmentDisputeRepository disputeRepository;
    private final AccountabilityAuditRepository auditRepository;
    private final ShipmentServiceClient shipmentServiceClient;
    private final DispatchServiceClient dispatchServiceClient;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom secureRandom;

    public AccountabilityService(
            DeliveryOtpRepository otpRepository,
            DeliveryProofRepository proofRepository,
            ShipmentDisputeRepository disputeRepository,
            AccountabilityAuditRepository auditRepository,
            ShipmentServiceClient shipmentServiceClient,
            DispatchServiceClient dispatchServiceClient,
            PasswordEncoder deliveryOtpPasswordEncoder,
            SecureRandom secureRandom) {
        this.otpRepository = otpRepository;
        this.proofRepository = proofRepository;
        this.disputeRepository = disputeRepository;
        this.auditRepository = auditRepository;
        this.shipmentServiceClient = shipmentServiceClient;
        this.dispatchServiceClient = dispatchServiceClient;
        this.passwordEncoder = deliveryOtpPasswordEncoder;
        this.secureRandom = secureRandom;
    }

    @Transactional
    public IssueDeliveryOtpResponse issueDeliveryOtp(long shipmentId, Jwt customerJwt) {
        requireRole(customerJwt, "CUSTOMER");
        ShipmentSnapshot shipment = shipmentServiceClient.getCustomerShipment(shipmentId, customerJwt.getTokenValue());
        long customerId = userId(customerJwt);
        if (shipment.customerId() != customerId) {
            throw new AccountabilityNotFoundException("Shipment was not found");
        }

        Instant now = Instant.now();
        DeliveryOtpChallenge existing = otpRepository.findByShipmentIdForUpdate(shipmentId).orElse(null);
        if (existing != null && existing.getVerifiedAt() != null) {
            throw new AccountabilityConflictException("Delivery code has already been verified");
        }
        if (existing != null && existing.getExpiresAt().isAfter(now)) {
            throw new AccountabilityConflictException("An active delivery code already exists");
        }

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        Instant expiresAt = now.plus(OTP_LIFETIME_MINUTES, ChronoUnit.MINUTES);
        if (existing == null) {
            existing = new DeliveryOtpChallenge(
                    shipmentId, customerId, passwordEncoder.encode(code), expiresAt);
        } else {
            existing.renew(customerId, passwordEncoder.encode(code), expiresAt);
        }
        otpRepository.save(existing);
        audit(shipmentId, customerId, "DELIVERY_OTP_ISSUED", "One-time delivery code issued");
        return new IssueDeliveryOtpResponse(shipmentId, code, expiresAt);
    }

    @Transactional(noRollbackFor = InvalidDeliveryOtpException.class)
    public DeliveryOtpVerificationResponse verifyDeliveryOtp(
            long shipmentId,
            VerifyDeliveryOtpRequest request,
            Jwt partnerJwt) {
        requireRole(partnerJwt, "DELIVERY_PARTNER");
        requireCurrentPartnerAssignment(shipmentId, partnerJwt);
        DeliveryOtpChallenge challenge = otpRepository.findByShipmentIdForUpdate(shipmentId)
                .orElseThrow(() -> new AccountabilityNotFoundException("Delivery code was not found"));
        Instant now = Instant.now();
        if (challenge.getVerifiedAt() != null) {
            throw new AccountabilityConflictException("Delivery code has already been used");
        }
        if (!challenge.getExpiresAt().isAfter(now)) {
            throw new AccountabilityConflictException("Delivery code has expired");
        }
        if (challenge.getAttemptCount() >= MAX_OTP_ATTEMPTS) {
            throw new AccountabilityConflictException("Delivery code attempt limit has been reached");
        }
        long partnerId = userId(partnerJwt);
        if (!passwordEncoder.matches(request.code(), challenge.getCodeHash())) {
            challenge.incrementAttemptCount();
            otpRepository.save(challenge);
            audit(shipmentId, partnerId, "DELIVERY_OTP_REJECTED", "Invalid delivery code attempt");
            throw new InvalidDeliveryOtpException();
        }

        challenge.verify(partnerId, now);
        otpRepository.save(challenge);
        audit(shipmentId, partnerId, "DELIVERY_OTP_VERIFIED", "Delivery code verified");
        return new DeliveryOtpVerificationResponse(shipmentId, true, now);
    }

    @Transactional(readOnly = true)
    public DeliveryOtpVerificationResponse getDeliveryOtpVerification(long shipmentId, Jwt partnerJwt) {
        requireRole(partnerJwt, "DELIVERY_PARTNER");
        requireCurrentPartnerAssignment(shipmentId, partnerJwt);
        long partnerId = userId(partnerJwt);
        DeliveryOtpChallenge challenge = otpRepository.findByShipmentId(shipmentId)
                .orElseThrow(() -> new AccountabilityNotFoundException("Delivery code was not found"));
        boolean verified = challenge.getVerifiedAt() != null
                && Long.valueOf(partnerId).equals(challenge.getVerifiedByPartnerId());
        return new DeliveryOtpVerificationResponse(
                shipmentId,
                verified,
                verified ? challenge.getVerifiedAt() : null);
    }

    @Transactional
    public DeliveryProofResponse submitDeliveryProof(
            long shipmentId,
            SubmitDeliveryProofRequest request,
            Jwt partnerJwt) {
        requireRole(partnerJwt, "DELIVERY_PARTNER");
        requireCurrentPartnerAssignment(shipmentId, partnerJwt);
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw new IllegalArgumentException("latitude and longitude must be supplied together");
        }
        long partnerId = userId(partnerJwt);
        boolean otpVerified = otpRepository.findByShipmentId(shipmentId)
                .filter(challenge -> challenge.getVerifiedAt() != null)
                .filter(challenge -> Long.valueOf(partnerId).equals(challenge.getVerifiedByPartnerId()))
                .isPresent();
        if (!otpVerified) {
            throw new AccountabilityConflictException("A verified delivery code is required before proof is recorded");
        }
        if (proofRepository.findByShipmentId(shipmentId).isPresent()) {
            throw new AccountabilityConflictException("Delivery proof has already been recorded");
        }

        DeliveryProof proof = proofRepository.save(new DeliveryProof(
                shipmentId,
                partnerId,
                request.proofType(),
                clean(request.recipientName()),
                clean(request.notes()),
                request.latitude(),
                request.longitude()));
        audit(shipmentId, partnerId, "DELIVERY_PROOF_RECORDED", "Delivery proof metadata recorded");
        return toResponse(proof);
    }

    @Transactional
    public DisputeResponse openDispute(long shipmentId, OpenDisputeRequest request, Jwt customerJwt) {
        requireRole(customerJwt, "CUSTOMER");
        ShipmentSnapshot shipment = shipmentServiceClient.getCustomerShipment(shipmentId, customerJwt.getTokenValue());
        long customerId = userId(customerJwt);
        if (shipment.customerId() != customerId) {
            throw new AccountabilityNotFoundException("Shipment was not found");
        }
        ShipmentDispute dispute = disputeRepository.save(new ShipmentDispute(
                shipmentId, customerId, request.category(), request.description()));
        audit(shipmentId, customerId, "DISPUTE_OPENED", "Customer opened a shipment dispute");
        return toResponse(dispute);
    }

    @Transactional(readOnly = true)
    public Page<DisputeResponse> listCustomerDisputes(long shipmentId, Jwt customerJwt, int page, int size) {
        requireRole(customerJwt, "CUSTOMER");
        ShipmentSnapshot shipment = shipmentServiceClient.getCustomerShipment(shipmentId, customerJwt.getTokenValue());
        if (shipment.customerId() != userId(customerJwt)) {
            throw new AccountabilityNotFoundException("Shipment was not found");
        }
        return disputeRepository.findAllByShipmentIdAndCustomerUserIdOrderByCreatedAtDesc(
                        shipmentId, userId(customerJwt), PageRequest.of(page, size))
                .map(AccountabilityService::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<DisputeResponse> listAllDisputes(int page, int size) {
        return disputeRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))
                .map(AccountabilityService::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<DisputeResponse> listMyDisputes(Jwt customerJwt, int page, int size) {
        requireRole(customerJwt, "CUSTOMER");
        return disputeRepository.findAllByCustomerUserIdOrderByCreatedAtDesc(
                        userId(customerJwt), PageRequest.of(page, size))
                .map(AccountabilityService::toResponse);
    }

    @Transactional
    public DisputeResponse updateDispute(long disputeId, UpdateDisputeRequest request, Jwt adminJwt) {
        requireRole(adminJwt, "ADMIN");
        ShipmentDispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new AccountabilityNotFoundException("Dispute was not found"));
        if (!isValidDisputeTransition(dispute.getStatus(), request.status())) {
            throw new AccountabilityConflictException(
                    "Dispute cannot move from " + dispute.getStatus() + " to " + request.status());
        }
        boolean terminal = request.status() == DisputeStatus.RESOLVED || request.status() == DisputeStatus.REJECTED;
        if (terminal && (request.resolutionNote() == null || request.resolutionNote().isBlank())) {
            throw new IllegalArgumentException("A resolution note is required for a completed dispute");
        }
        dispute.updateStatus(request.status(), request.resolutionNote(), userId(adminJwt));
        audit(dispute.getShipmentId(), userId(adminJwt), "DISPUTE_STATUS_UPDATED", request.status().name());
        return toResponse(dispute);
    }

    private void requireCurrentPartnerAssignment(long shipmentId, Jwt jwt) {
        if (!dispatchServiceClient.isCurrentPartnerAssigned(shipmentId, jwt.getTokenValue())) {
            throw new AccountabilityNotFoundException("Active shipment assignment was not found");
        }
    }

    private void audit(long shipmentId, long actorUserId, String eventType, String details) {
        auditRepository.save(new AccountabilityAuditEvent(shipmentId, actorUserId, eventType, details));
    }

    private static boolean isValidDisputeTransition(DisputeStatus current, DisputeStatus next) {
        return switch (current) {
            case OPEN -> next == DisputeStatus.UNDER_INVESTIGATION
                    || next == DisputeStatus.RESOLVED
                    || next == DisputeStatus.REJECTED;
            case UNDER_INVESTIGATION -> next == DisputeStatus.RESOLVED || next == DisputeStatus.REJECTED;
            case RESOLVED, REJECTED -> false;
        };
    }

    private static void requireRole(Jwt jwt, String requiredRole) {
        List<String> roles = jwt.getClaimAsStringList("roles");
        if (roles == null || !roles.contains(requiredRole)) {
            throw new AccountabilityConflictException("The authenticated role cannot perform this action");
        }
    }

    private static long userId(Jwt jwt) {
        Object value = jwt.getClaim("uid");
        if (value instanceof Number number && number.longValue() > 0) {
            return number.longValue();
        }
        throw new AccountabilityConflictException("JWT does not contain a valid user ID");
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static DisputeResponse toResponse(ShipmentDispute dispute) {
        return new DisputeResponse(
                dispute.getId(),
                dispute.getShipmentId(),
                dispute.getCustomerUserId(),
                dispute.getCategory(),
                dispute.getStatus(),
                dispute.getDescription(),
                dispute.getResolutionNote(),
                dispute.getResolvedByUserId(),
                dispute.getCreatedAt(),
                dispute.getUpdatedAt());
    }

    private static DeliveryProofResponse toResponse(DeliveryProof proof) {
        return new DeliveryProofResponse(
                proof.getId(),
                proof.getShipmentId(),
                proof.getPartnerUserId(),
                proof.getProofType(),
                proof.getRecipientName(),
                proof.getNotes(),
                proof.getLatitude(),
                proof.getLongitude(),
                proof.getRecordedAt());
    }
}
