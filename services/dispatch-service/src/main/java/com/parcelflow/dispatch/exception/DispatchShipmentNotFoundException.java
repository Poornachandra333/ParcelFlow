package com.parcelflow.dispatch.exception;

public class DispatchShipmentNotFoundException extends RuntimeException {

    public DispatchShipmentNotFoundException() {
        super("Shipment not found");
    }
}
