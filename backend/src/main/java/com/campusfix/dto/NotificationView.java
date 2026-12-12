package com.campusfix.dto;

/** One notification as the app shows it. Dates are sent as text. */
public record NotificationView(
        Long id,
        Long ticketId,
        String title,
        String message,
        boolean read,
        String sentAt) {
}
