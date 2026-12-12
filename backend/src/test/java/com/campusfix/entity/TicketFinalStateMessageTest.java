package com.campusfix.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.campusfix.exception.InvalidStatusTransitionException;
import org.junit.Test;

public class TicketFinalStateMessageTest {

    private static Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    @Test
    public void confirm_closedTicket_messageSaysTheTicketIsAlreadyClosed() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.resolve("replaced the washer");
        ticket.confirm(5);

        InvalidStatusTransitionException ex = assertThrows(
                InvalidStatusTransitionException.class, () -> ticket.confirm(5));

        assertEquals("Ticket is already CLOSED and cannot be changed", ex.getMessage());
    }

    @Test
    public void changeStatus_rejectedTicket_messageSaysTheTicketIsAlreadyRejected() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.UNDER_REVIEW);
        ticket.reject("duplicate report");

        InvalidStatusTransitionException ex = assertThrows(
                InvalidStatusTransitionException.class,
                () -> ticket.changeStatus(TicketStatus.ASSIGNED));

        assertEquals("Ticket is already REJECTED and cannot be changed", ex.getMessage());
    }

    @Test
    public void changeStatus_invalidMoveFromLiveState_keepsTheMoveMessage() {
        Ticket ticket = newTicket();

        InvalidStatusTransitionException ex = assertThrows(
                InvalidStatusTransitionException.class,
                () -> ticket.changeStatus(TicketStatus.RESOLVED));

        assertEquals("Ticket cannot move from REPORTED to RESOLVED", ex.getMessage());
    }
}