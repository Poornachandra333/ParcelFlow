package com.parcelflow.accountability.exception;

public class InvalidDeliveryOtpException extends RuntimeException {

    public InvalidDeliveryOtpException() {
        super("Delivery code is invalid");
    }
}
