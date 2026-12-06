package com.parcelflow.shipment.exception;

public class ShipmentNotFoundException extends RuntimeException {

    public ShipmentNotFoundException() {
        super("Shipment not found");
    }
}
