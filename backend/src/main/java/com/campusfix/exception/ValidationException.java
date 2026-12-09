package com.campusfix.exception;

/** Thrown when one field of a request is not acceptable. Becomes HTTP 400. */
public class ValidationException extends RuntimeException {

    private final String field;

    public ValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    /** @return the name of the field that was rejected */
    public String getField() {
        return field;
    }
}