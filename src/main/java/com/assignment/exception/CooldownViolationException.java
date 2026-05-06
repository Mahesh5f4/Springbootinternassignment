package com.assignment.exception;

public class CooldownViolationException extends RuntimeException {
    public CooldownViolationException(String message) {
        super(message);
    }

    public CooldownViolationException(String message, Throwable cause) {
        super(message, cause);
    }
}
