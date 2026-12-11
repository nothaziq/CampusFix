package com.campusfix.exception;

/** Thrown by an AI gateway when it cannot answer, for example on a timeout or a bad reply. */
public class AIServiceException extends RuntimeException {

    public AIServiceException(String message) {
        super(message);
    }

    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}