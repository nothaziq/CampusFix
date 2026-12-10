package com.campusfix.exception;

/** Thrown when something the caller asked for does not exist. Becomes HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}