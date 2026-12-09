package com.campusfix.exception;

/** Thrown when an email or password is wrong. Becomes HTTP 401. */
public class InvalidCredentialsException extends RuntimeException {

    public InvalidCredentialsException(String message) {
        super(message);
    }
}