package com.campusfix.dto;

/** Reply to a successful registration. */
public record RegisteredUser(Long userId, String email, String role) {
}