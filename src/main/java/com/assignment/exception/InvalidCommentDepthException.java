package com.assignment.exception;

public class InvalidCommentDepthException extends RuntimeException {
    public InvalidCommentDepthException(String message) {
        super(message);
    }

    public InvalidCommentDepthException(String message, Throwable cause) {
        super(message, cause);
    }
}
