package com.parcelflow.dispatch.service;

import java.util.List;

import com.parcelflow.dispatch.dto.AssignmentHistoryResponse;
import com.parcelflow.dispatch.dto.DispatchResponse;
import com.parcelflow.dispatch.dto.PartnerAssignmentResponse;
import com.parcelflow.dispatch.dto.ShipmentDetailsResponse;
import com.parcelflow.dispatch.entity.AssignmentStatus;
import com.parcelflow.dispatch.entity.DispatchAssignment;
import com.parcelflow.dispatch.entity.DispatchRecord;
import com.parcelflow.dispatch.entity.DispatchStatus;
import com.parcelflow.dispatch.entity.PartnerProfile;
import com.parcelflow.dispatch.exception.DispatchConflictException;
import com.parcelflow.dispatch.exception.DispatchNotFoundException;
import com.parcelflow.dispatch.repository.DispatchAssignmentRepository;
import com.parcelflow.dispatch.repository.DispatchRecordRepository;
import com.parcelflow.dispatch.security.JwtUserId;
import org.springframework.data.domain.Sort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DispatchCommandService {

    private static final List<AssignmentStatus> ACTIVE_ASSIGNMENT_STATUSES =
            List.of(AssignmentStatus.ASSIGNED, AssignmentStatus.ACCEPTED);
    private static final List<AssignmentStatus> PARTNER_VISIBLE_STATUSES =
            List.of(AssignmentStatus.ASSIGNED, AssignmentStatus.ACCEPTED);

    private final DispatchRecordRepository dispatchRepository;
    private final DispatchAssignmentRepository assignmentRepository;
    private final PartnerService partnerService;

    public DispatchCommandService(
            DispatchRecordRepository dispatchRepository,
            DispatchAssignmentRepository assignmentRepository,
            PartnerService partnerService) {
        this.dispatchRepository = dispatchRepository;
        this.assignmentRepository = assignmentRepository;
        this.partnerService = partnerService;
    }

    @Transactional
    public DispatchResponse assign(ShipmentDetailsResponse shipment, long partnerUserId, Jwt adminJwt) {
        long shipmentId = shipment.id();
        if (dispatchRepository.existsByShipmentId(shipmentId)) {
            throw new DispatchConflictException("Shipment already has a dispatch record");
        }
        PartnerProfile partner = partnerService.requireEligible(partnerUserId);
        DispatchRecord record = dispatchRepository.saveAndFlush(new DispatchRecord(shipmentId, shipment.summary()));
        record.assignTo(partner.getIdentityUserId());
        assignmentRepository.save(new DispatchAssignment(record, partnerUserId, JwtUserId.from(adminJwt)));
        return toResponse(record);
    }

    @Transactional
    public DispatchResponse reassign(
            ShipmentDetailsResponse shipment,
            long partnerUserId,
            String reason,
            Jwt adminJwt) {
        long shipmentId = shipment.id();
        DispatchRecord record = dispatchRepository.findByShipmentId(shipmentId)
                .orElseThrow(DispatchNotFoundException::new);
        if (record.getStatus() == DispatchStatus.CANCELLED) {
            throw new DispatchConflictException("A cancelled dispatch cannot be reassigned");
        }
        PartnerProfile partner = partnerService.requireEligible(partnerUserId);
        assignmentRepository.findFirstByDispatchRecord_IdAndStatusInOrderByAssignedAtDesc(
                        record.getId(), ACTIVE_ASSIGNMENT_STATUSES)
                .ifPresent(assignment -> assignment.supersede(reason));
        record.reassignTo(partner.getIdentityUserId(), reason);
        record.updateShipmentSnapshot(shipment.summary());
        assignmentRepository.save(new DispatchAssignment(record, partnerUserId, JwtUserId.from(adminJwt)));
        return toResponse(record);
    }

    @Transactional
    public DispatchResponse cancel(long shipmentId, String reason) {
        DispatchRecord record = dispatchRepository.findByShipmentId(shipmentId)
                .orElseThrow(DispatchNotFoundException::new);
        if (record.getStatus() == DispatchStatus.CANCELLED) {
            throw new DispatchConflictException("Dispatch is already cancelled");
        }
        assignmentRepository.findFirstByDispatchRecord_IdAndStatusInOrderByAssignedAtDesc(
                        record.getId(), ACTIVE_ASSIGNMENT_STATUSES)
                .ifPresent(assignment -> assignment.cancel(reason));
        record.cancel(reason);
        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<DispatchResponse> listDispatches() {
        return dispatchRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .map(DispatchCommandService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public DispatchResponse getDispatch(long shipmentId) {
        return dispatchRepository.findByShipmentId(shipmentId)
                .map(DispatchCommandService::toResponse)
                .orElseThrow(DispatchNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public List<AssignmentHistoryResponse> history(long shipmentId) {
        DispatchRecord record = dispatchRepository.findByShipmentId(shipmentId)
                .orElseThrow(DispatchNotFoundException::new);
        return assignmentRepository.findAllByDispatchRecord_IdOrderByAssignedAtAsc(record.getId()).stream()
                .map(DispatchCommandService::toHistoryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PartnerAssignmentResponse> partnerAssignments(long partnerUserId) {
        return assignmentRepository
                .findAllByPartnerUserIdAndStatusInOrderByAssignedAtDesc(
                        partnerUserId, PARTNER_VISIBLE_STATUSES)
                .stream()
                .map(DispatchCommandService::toPartnerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PartnerAssignmentResponse partnerAssignment(long assignmentId, long partnerUserId) {
        return assignmentRepository.findByIdAndPartnerUserId(assignmentId, partnerUserId)
                .map(DispatchCommandService::toPartnerResponse)
                .orElseThrow(DispatchNotFoundException::new);
    }

    @Transactional
    public PartnerAssignmentResponse accept(long assignmentId, Jwt partnerJwt) {
        long partnerUserId = JwtUserId.from(partnerJwt);
        partnerService.requireEligible(partnerUserId);
        DispatchAssignment assignment = findPartnerAssignment(assignmentId, partnerUserId);
        DispatchRecord record = requireCurrentAssignment(assignment, partnerUserId);
        assignment.accept();
        record.accept();
        return toPartnerResponse(assignment);
    }

    @Transactional
    public PartnerAssignmentResponse reject(long assignmentId, String reason, Jwt partnerJwt) {
        long partnerUserId = JwtUserId.from(partnerJwt);
        partnerService.requireEligible(partnerUserId);
        DispatchAssignment assignment = findPartnerAssignment(assignmentId, partnerUserId);
        DispatchRecord record = requireCurrentAssignment(assignment, partnerUserId);
        assignment.reject(reason);
        record.requireReassignment();
        return toPartnerResponse(assignment);
    }

    private DispatchAssignment findPartnerAssignment(long assignmentId, long partnerUserId) {
        return assignmentRepository.findByIdAndPartnerUserId(assignmentId, partnerUserId)
                .orElseThrow(DispatchNotFoundException::new);
    }

    private static DispatchRecord requireCurrentAssignment(
            DispatchAssignment assignment,
            long partnerUserId) {
        DispatchRecord record = assignment.getDispatchRecord();
        if (assignment.getStatus() != AssignmentStatus.ASSIGNED
                || record.getStatus() != DispatchStatus.ASSIGNED
                || !Long.valueOf(partnerUserId).equals(record.getCurrentPartnerId())) {
            throw new DispatchConflictException("Assignment is no longer available for this action");
        }
        return record;
    }

    private static DispatchResponse toResponse(DispatchRecord record) {
        return new DispatchResponse(
                record.getId(),
                record.getShipmentId(),
                record.getStatus(),
                record.getCurrentPartnerId(),
                record.getLastChangeReason(),
                record.getShipmentSummary(),
                record.getCreatedAt(),
                record.getUpdatedAt());
    }

    private static AssignmentHistoryResponse toHistoryResponse(DispatchAssignment assignment) {
        return new AssignmentHistoryResponse(
                assignment.getId(),
                assignment.getPartnerUserId(),
                assignment.getAssignedByUserId(),
                assignment.getStatus(),
                assignment.getReason(),
                assignment.getAssignedAt(),
                assignment.getUpdatedAt());
    }

    private static PartnerAssignmentResponse toPartnerResponse(DispatchAssignment assignment) {
        DispatchRecord record = assignment.getDispatchRecord();
        return new PartnerAssignmentResponse(
                assignment.getId(),
                record.getShipmentId(),
                assignment.getStatus(),
                record.getStatus(),
                assignment.getAssignedAt(),
                assignment.getAssignedByUserId(),
                record.getShipmentSummary());
    }
}
