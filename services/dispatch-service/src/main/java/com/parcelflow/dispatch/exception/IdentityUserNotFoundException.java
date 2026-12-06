package com.parcelflow.dispatch.exception;

public class IdentityUserNotFoundException extends RuntimeException {

    public IdentityUserNotFoundException() {
        super("Identity user not found");
    }
}
