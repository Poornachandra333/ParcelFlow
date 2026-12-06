package com.parcelflow.dispatch.exception;

public class DispatchNotFoundException extends RuntimeException {

    public DispatchNotFoundException() {
        super("Dispatch record not found");
    }
}
