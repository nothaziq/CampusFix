package com.campusfix.api;

import com.campusfix.exception.InvalidStatusTransitionException;
import com.campusfix.exception.ReopenWindowException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({InvalidStatusTransitionException.class, ReopenWindowException.class})
    public ResponseEntity<Map<String, Object>> handleConflict(RuntimeException ex) {
        log.warn("Status change rejected: {}", ex.getMessage());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", 409);
        body.put("error", ex instanceof ReopenWindowException
                ? "REOPEN_WINDOW_CLOSED" : "INVALID_STATUS_TRANSITION");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }
}