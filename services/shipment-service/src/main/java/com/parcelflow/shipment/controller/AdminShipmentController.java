package com.parcelflow.shipment.controller;

import java.util.List;

import com.parcelflow.shipment.dto.ShipmentResponse;
import com.parcelflow.shipment.service.ShipmentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/shipments")
public class AdminShipmentController {

    private final ShipmentService shipmentService;

    public AdminShipmentController(ShipmentService shipmentService) {
        this.shipmentService = shipmentService;
    }

    @GetMapping
    public List<ShipmentResponse> listAllShipments() {
        return shipmentService.listAll();
    }

    @GetMapping("/{id}")
    public ShipmentResponse getShipment(@PathVariable long id) {
        return shipmentService.getById(id);
    }
}
