package com.campusfix.control;

import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import java.util.Objects;

/** The one rule for who may see a ticket: its reporter, its assignee, or an admin. */
final class TicketAccess {

    private TicketAccess() {
        // not instantiated: only static helpers
    }

    /**
     * Tells whether a user may see a ticket.
     *
     * @param user the signed-in user; must not be null
     * @param ticket the ticket being asked for; must not be null
     * @return true for an admin, for the student who reported the ticket, and for the
     *         staff member it is assigned to
     */
    static boolean canView(User user, Ticket ticket) {
        return switch (user.getRole()) {
            case ADMIN -> true;
            case STUDENT -> Objects.equals(ticket.getReporter().getUserId(), user.getUserId());
            case STAFF -> ticket.getAssignee() != null
                    && Objects.equals(ticket.getAssignee().getUserId(), user.getUserId());
        };
    }
}