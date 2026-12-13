package com.campusfix.exception;

/** Thrown when a ticket is asked to move to a status the rules do not allow. */
public class InvalidStatusTransitionException extends RuntimeException {

    /**
     * @param message which move was refused, for example
     *                "Ticket cannot move from ASSIGNED to RESOLVED"
     */
    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}