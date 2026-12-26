package com.atharva.electricityservicemanagement.common.exception;

//becomes HTTP 429
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
