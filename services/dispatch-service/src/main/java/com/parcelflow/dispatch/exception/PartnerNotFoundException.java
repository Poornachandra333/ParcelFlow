package com.parcelflow.dispatch.exception;

public class PartnerNotFoundException extends RuntimeException {

    public PartnerNotFoundException() {
        super("Delivery partner profile not found");
    }
}
