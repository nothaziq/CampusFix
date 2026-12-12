package com.campusfix.api;

import static org.junit.Assert.assertEquals;

import com.campusfix.exception.AccountLockedException;
import com.campusfix.exception.InvalidCredentialsException;
import com.campusfix.exception.ValidationException;
import java.util.Map;
import org.junit.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

public class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    public void handleValidation_fieldProblem_answers400WithFieldErrors() {
        ResponseEntity<Map<String, Object>> response = handler.handleValidation(
                new ValidationException("email", "Use your @example.edu university email"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("VALIDATION_FAILED", response.getBody().get("error"));
        assertEquals(Map.of("email", "Use your @example.edu university email"),
                response.getBody().get("fieldErrors"));
    }

    @Test
    public void handleBadCredentials_wrongLogin_answers401() {
        ResponseEntity<Map<String, Object>> response = handler.handleBadCredentials(
                new InvalidCredentialsException("Invalid email or password"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("BAD_CREDENTIALS", response.getBody().get("error"));
    }

    @Test
    public void handleAccountLocked_lockedAccount_answers401WithAccountLockedCode() {
        ResponseEntity<Map<String, Object>> response = handler.handleAccountLocked(
                new AccountLockedException("Too many failed attempts. Try again in 15 minutes."));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("ACCOUNT_LOCKED", response.getBody().get("error"));
    }
}