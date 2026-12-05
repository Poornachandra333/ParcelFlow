package com.parcelflow.identity.exception;

public class IdentityUserNotFoundException extends RuntimeException {

    public IdentityUserNotFoundException() {
        super("The authenticated user no longer exists");
    }
}
