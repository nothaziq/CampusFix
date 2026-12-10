package com.campusfix.dto;

/** One row of the ticket list. Enum values and dates are sent as text. */
public record TicketSummary(
        Long id,
        String displayId,
        String title,
        String status,
        String category,
        String priority,
        LocationInfo location,
        String createdAt) {
}