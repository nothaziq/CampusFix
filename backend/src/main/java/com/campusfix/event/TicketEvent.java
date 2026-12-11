package com.campusfix.event;

import com.campusfix.entity.TicketStatus;
import java.time.LocalDateTime;

/**
 * Something that happened to a ticket: it moved from one status to another.
 * Listeners receive this instead of the ticket itself, so they cannot change it.
 *
 * @param ticketId   the ticket that changed; null if it has not been saved yet
 * @param oldStatus  the status before the change
 * @param newStatus  the status after the change
 * @param occurredAt when the change happened
 */
public record TicketEvent(Long ticketId, TicketStatus oldStatus, TicketStatus newStatus,
                          LocalDateTime occurredAt) {
}
