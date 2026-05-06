package com.assignment.exception;

public class ConcurrencyLimitExceededException extends RuntimeException {
    public ConcurrencyLimitExceededException(String message) {
        super(message);
    }

    public ConcurrencyLimitExceededException(String message, Throwable cause) {
        super(message, cause);
    }
}
