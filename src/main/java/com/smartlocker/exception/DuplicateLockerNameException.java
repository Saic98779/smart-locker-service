package com.smartlocker.exception;

public class DuplicateLockerNameException extends RuntimeException {
    public DuplicateLockerNameException(String message) {
        super(message);
    }
}
