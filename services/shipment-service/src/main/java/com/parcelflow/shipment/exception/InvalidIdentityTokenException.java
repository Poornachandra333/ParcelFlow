package com.parcelflow.shipment.exception;

public class InvalidIdentityTokenException extends RuntimeException {

    public InvalidIdentityTokenException() {
        super("The access token is missing a valid identity");
    }
}
