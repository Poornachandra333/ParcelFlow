package com.parcelflow.dispatch.service;

import java.util.List;

import com.parcelflow.dispatch.client.IdentityServiceClient;
import com.parcelflow.dispatch.client.ShipmentServiceClient;
import com.parcelflow.dispatch.dto.AssignmentHistoryResponse;
import com.parcelflow.dispatch.dto.DispatchResponse;
import com.parcelflow.dispatch.dto.PartnerAssignmentResponse;
import com.parcelflow.dispatch.dto.ShipmentDetailsResponse;
import com.parcelflow.dispatch.security.JwtUserId;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class DispatchService {

    private final ShipmentServiceClient shipmentServiceClient;
    private final IdentityServiceClient identityServiceClient;
    private final DispatchCommandService commandService;

    public DispatchService(
            ShipmentServiceClient shipmentServiceClient,
            IdentityServiceClient identityServiceClient,
            DispatchCommandService commandService) {
        this.shipmentServiceClient = shipmentServiceClient;
        this.identityServiceClient = identityServiceClient;
        this.commandService = commandService;
    }

    public DispatchResponse assign(long shipmentId, long partnerUserId, Jwt adminJwt) {
        identityServiceClient.requireDeliveryPartner(partnerUserId, adminJwt.getTokenValue());
        ShipmentDetailsResponse shipment = shipmentServiceClient.getShipment(shipmentId, adminJwt.getTokenValue());
        return commandService.assign(shipment, partnerUserId, adminJwt);
    }

    public DispatchResponse reassign(long shipmentId, long partnerUserId, String reason, Jwt adminJwt) {
        identityServiceClient.requireDeliveryPartner(partnerUserId, adminJwt.getTokenValue());
        ShipmentDetailsResponse shipment = shipmentServiceClient.getShipment(shipmentId, adminJwt.getTokenValue());
        return commandService.reassign(shipment, partnerUserId, reason, adminJwt);
    }

    public DispatchResponse cancel(long shipmentId, String reason) {
        return commandService.cancel(shipmentId, reason);
    }

    public List<DispatchResponse> listDispatches() {
        return commandService.listDispatches();
    }

    public DispatchResponse getDispatch(long shipmentId) {
        return commandService.getDispatch(shipmentId);
    }

    public List<AssignmentHistoryResponse> history(long shipmentId) {
        return commandService.history(shipmentId);
    }

    public List<PartnerAssignmentResponse> partnerAssignments(Jwt partnerJwt) {
        return commandService.partnerAssignments(JwtUserId.from(partnerJwt));
    }

    public PartnerAssignmentResponse partnerAssignment(long assignmentId, Jwt partnerJwt) {
        return commandService.partnerAssignment(assignmentId, JwtUserId.from(partnerJwt));
    }

    public PartnerAssignmentResponse accept(long assignmentId, Jwt partnerJwt) {
        return commandService.accept(assignmentId, partnerJwt);
    }

    public PartnerAssignmentResponse reject(long assignmentId, String reason, Jwt partnerJwt) {
        return commandService.reject(assignmentId, reason, partnerJwt);
    }
}
