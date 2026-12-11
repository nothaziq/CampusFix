package com.campusfix.dto;

/** Body of POST /api/tickets/{id}/reopen. */
public record ReopenRequest(String reason) {
}