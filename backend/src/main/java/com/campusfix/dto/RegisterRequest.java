package com.campusfix.dto;

/** Body of POST /api/auth/register. */
public record RegisterRequest(
        String fullName,
        String email,
        String password,
        String studentId,
        String program,
        int semester) {
}