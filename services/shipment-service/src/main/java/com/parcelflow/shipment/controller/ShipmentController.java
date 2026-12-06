package com.parcelflow.shipment.controller;

import java.net.URI;
import java.util.List;

import com.parcelflow.shipment.dto.CreateShipmentRequest;
import com.parcelflow.shipment.dto.ShipmentResponse;
import com.parcelflow.shipment.service.ShipmentService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/shipments")
public class ShipmentController {

    private final ShipmentService shipmentService;

    public ShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @PostMapping
    public ResponseEntity<ShipmentResponse> create(
            @Valid @RequestBody CreateShipmentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        ShipmentResponse response = shipmentService.createForCustomer(request, jwt);
        return ResponseEntity.created(URI.create("/api/shipments/" + response.id())).body(response);
    }

    @GetMapping
    public List<ShipmentResponse> listCustomerShipments(@AuthenticationPrincipal Jwt jwt) {
        return shipmentService.listForCustomer(jwt);
    }

    @GetMapping("/{id}")
    public ShipmentResponse getCustomerShipment(
            @PathVariable long id,
            @AuthenticationPrincipal Jwt jwt) {
        return shipmentService.getForCustomer(id, jwt);
    }
}
