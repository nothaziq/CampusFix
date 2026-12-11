package com.campusfix.exception;

/** Thrown when an account is locked after too many failed logins. Becomes HTTP 401. */
public class AccountLockedException extends RuntimeException {

    public AccountLockedException(String message) {
        super(message);
    }
}