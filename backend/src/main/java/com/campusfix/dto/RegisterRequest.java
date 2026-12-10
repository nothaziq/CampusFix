package com.campusfix.dto;

/**
 * Body of POST /api/auth/register.
 * program and semester are optional; semester is read as 0 when it is missing.
 */
public record RegisterRequest(
        String fullName,
        String email,
        String password,
        String studentId,
        String program,
        Integer semester) {
}