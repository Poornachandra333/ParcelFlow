package com.parcelflow.dispatch.service;

import java.util.List;

import com.parcelflow.dispatch.client.IdentityServiceClient;
import com.parcelflow.dispatch.dto.PartnerProfileResponse;
import com.parcelflow.dispatch.entity.PartnerProfile;
import com.parcelflow.dispatch.entity.PartnerVerificationStatus;
import com.parcelflow.dispatch.exception.DispatchConflictException;
import com.parcelflow.dispatch.exception.InvalidDeliveryPartnerException;
import com.parcelflow.dispatch.exception.PartnerNotFoundException;
import com.parcelflow.dispatch.repository.PartnerProfileRepository;
import com.parcelflow.dispatch.security.JwtUserId;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PartnerService {

    private final PartnerProfileRepository partnerRepository;
    private final IdentityServiceClient identityServiceClient;

    public PartnerService(
            PartnerProfileRepository partnerRepository,
            IdentityServiceClient identityServiceClient) {
        this.partnerRepository = partnerRepository;
        this.identityServiceClient = identityServiceClient;
    }

    public PartnerProfileResponse register(long identityUserId, Jwt adminJwt) {
        var identityUser = identityServiceClient.requireDeliveryPartner(identityUserId, adminJwt.getTokenValue());
        if (partnerRepository.existsById(identityUserId)) {
            throw new DispatchConflictException("Delivery partner is already registered");
        }
        PartnerProfile profile = partnerRepository.saveAndFlush(
                new PartnerProfile(identityUserId, identityUser.fullName()));
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public List<PartnerProfileResponse> list() {
        return partnerRepository.findAll(Sort.by(Sort.Direction.ASC, "identityUserId")).stream()
                .map(PartnerService::toResponse)
                .toList();
    }

    @Transactional
    public PartnerProfileResponse verify(long identityUserId, long adminUserId) {
        PartnerProfile profile = findPartner(identityUserId);
        profile.verify(adminUserId);
        return toResponse(profile);
    }

    @Transactional
    public PartnerProfileResponse reject(long identityUserId, String reason) {
        PartnerProfile profile = findPartner(identityUserId);
        profile.reject(reason);
        return toResponse(profile);
    }

    @Transactional
    public PartnerProfileResponse activate(long identityUserId) {
        PartnerProfile profile = findPartner(identityUserId);
        profile.activate();
        return toResponse(profile);
    }

    @Transactional
    public PartnerProfileResponse deactivate(long identityUserId) {
        PartnerProfile profile = findPartner(identityUserId);
        profile.deactivate();
        return toResponse(profile);
    }

    @Transactional(readOnly = true)
    public PartnerProfile requireEligible(long identityUserId) {
        PartnerProfile profile = findPartner(identityUserId);
        if (profile.getVerificationStatus() != PartnerVerificationStatus.VERIFIED || !profile.isActive()) {
            throw new InvalidDeliveryPartnerException(
                    "Only verified and active delivery partners can receive assignments");
        }
        return profile;
    }

    private PartnerProfile findPartner(long identityUserId) {
        return partnerRepository.findById(identityUserId)
                .orElseThrow(PartnerNotFoundException::new);
    }

    private static PartnerProfileResponse toResponse(PartnerProfile profile) {
        return new PartnerProfileResponse(
                profile.getIdentityUserId(),
                profile.getDisplayName(),
                profile.getVerificationStatus(),
                profile.isActive(),
                profile.getVerifiedByUserId(),
                profile.getVerifiedAt(),
                profile.getRejectionReason(),
                profile.getCreatedAt(),
                profile.getUpdatedAt());
    }
}
