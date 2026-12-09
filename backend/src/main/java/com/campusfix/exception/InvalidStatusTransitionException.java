package com.campusfix.exception;

/** Thrown when a ticket is asked to move to a status the rules do not allow. */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}