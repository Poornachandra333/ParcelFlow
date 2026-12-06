package com.parcelflow.dispatch.exception;

public class InvalidIdentityTokenException extends RuntimeException {

    public InvalidIdentityTokenException() {
        super("The access token does not contain a valid user ID");
    }
}
