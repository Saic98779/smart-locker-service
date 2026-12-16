package com.smartlocker.exception;

public class InvalidPickupCodeException extends RuntimeException {
    public InvalidPickupCodeException(String message) {
        super(message);
    }
}
