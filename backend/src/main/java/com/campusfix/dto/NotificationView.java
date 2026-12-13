package com.campusfix.dto;

/**
 * One notification as the app shows it. Dates are sent as text.
 *
 * @param id       the notification id
 * @param ticketId the ticket it is about, or null
 * @param title    the short title, for example "CF-1024 assigned"
 * @param message  the message text
 * @param read     true once the user has seen it
 * @param sentAt   when it was created, as an ISO-8601 UTC string
 */
public record NotificationView(
        Long id,
        Long ticketId,
        String title,
        String message,
        boolean read,
        String sentAt) {
}
