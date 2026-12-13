package com.campusfix.exception;

/** Thrown when a student tries to reopen a ticket that is not in the RESOLVED state. */
public class ReopenWindowException extends RuntimeException {

    /**
     * @param message why the ticket cannot be reopened, including its current status
     */
    public ReopenWindowException(String message) {
        super(message);
    }
}