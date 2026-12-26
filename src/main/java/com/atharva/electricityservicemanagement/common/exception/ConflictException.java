package com.atharva.electricityservicemanagement.common.exception;

//the request is valid, but not in the current state of the record. Becomes HTTP 409
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
