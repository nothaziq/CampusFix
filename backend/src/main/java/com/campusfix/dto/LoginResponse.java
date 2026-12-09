package com.campusfix.dto;

/** Reply to a successful login. */
public record LoginResponse(
        String token,
        long expiresInSeconds,
        Long userId,
        String fullName,
        String role) {
}