package com.campusfix.dto;

/** Answer to a new ticket: enough for the app to show the confirmation. */
public record TicketCreated(Long id, String displayId, String status) {
}