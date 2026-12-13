package com.campusfix.api;

import com.campusfix.exception.AccountLockedException;
import com.campusfix.exception.InvalidCredentialsException;
import com.campusfix.exception.InvalidStatusTransitionException;
import com.campusfix.exception.NotFoundException;
import com.campusfix.exception.ReopenWindowException;
import com.campusfix.exception.ValidationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Turns exceptions into the JSON error bodies described in docs/api-contract.md. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Answers 409 when a status change breaks the ticket life-cycle rules.
     *
     * @param ex an invalid transition or a reopen of a ticket that is not RESOLVED
     * @return the error body, with error INVALID_STATUS_TRANSITION or REOPEN_WINDOW_CLOSED
     */
    @ExceptionHandler({InvalidStatusTransitionException.class, ReopenWindowException.class})
    public ResponseEntity<Map<String, Object>> handleConflict(RuntimeException ex) {
        log.warn("Status change rejected: {}", ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.CONFLICT.value());
        body.put("error", ex instanceof ReopenWindowException
                ? "REOPEN_WINDOW_CLOSED" : "INVALID_STATUS_TRANSITION");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * Answers 400 when a request field is missing or invalid.
     *
     * @param ex the validation failure, which names the field
     * @return the error body with error VALIDATION_FAILED and a fieldErrors map
     */
    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(ValidationException ex) {
        log.warn("Validation failed for {}: {}", ex.getField(), ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.BAD_REQUEST.value());
        body.put("error", "VALIDATION_FAILED");
        body.put("message", ex.getMessage());
        body.put("fieldErrors", Map.of(ex.getField(), ex.getMessage()));
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    /**
     * Answers 401 when the email or password is wrong.
     *
     * @param ex the failed login
     * @return the error body with error BAD_CREDENTIALS
     */
    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(
            InvalidCredentialsException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("error", "BAD_CREDENTIALS");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    /**
     * Answers 401 when the account is locked after too many wrong passwords.
     *
     * @param ex the locked account
     * @return the error body with error ACCOUNT_LOCKED
     */
    @ExceptionHandler(AccountLockedException.class)
    public ResponseEntity<Map<String, Object>> handleAccountLocked(AccountLockedException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.UNAUTHORIZED.value());
        body.put("error", "ACCOUNT_LOCKED");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    /**
     * Answers 403 when the caller is not allowed to do what they asked.
     *
     * @param ex the refused access
     * @return the error body with error FORBIDDEN
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleForbidden(AccessDeniedException ex) {
        log.warn("Access denied: {}", ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.FORBIDDEN.value());
        body.put("error", "FORBIDDEN");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    /**
     * Answers 404 when the thing asked for does not exist.
     *
     * @param ex the missing item
     * @return the error body with error NOT_FOUND
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(NotFoundException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", "NOT_FOUND");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }
}