package com.campusfix.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import com.campusfix.exception.InvalidStatusTransitionException;
import org.junit.Test;

public class TicketConfirmBoundaryTest {

    private static Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    private static Ticket resolvedTicket() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.resolve("replaced the washer");
        return ticket;
    }

    @Test
    public void confirm_ratingZero_isRejectedAndTicketStaysResolved() {
        Ticket ticket = resolvedTicket();

        assertThrows(IllegalArgumentException.class, () -> ticket.confirm(0));

        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
        assertNull(ticket.getRating());
    }

    @Test
    public void confirm_ratingOne_closesTheTicketWithThatRating() {
        Ticket ticket = resolvedTicket();

        ticket.confirm(1);

        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertEquals(Integer.valueOf(1), ticket.getRating());
    }

    @Test
    public void confirm_ratingFive_closesTheTicketWithThatRating() {
        Ticket ticket = resolvedTicket();

        ticket.confirm(5);

        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        assertEquals(Integer.valueOf(5), ticket.getRating());
    }

    @Test
    public void confirm_ratingSix_isRejectedAndTicketStaysResolved() {
        Ticket ticket = resolvedTicket();

        assertThrows(IllegalArgumentException.class, () -> ticket.confirm(6));

        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
        assertNull(ticket.getRating());
    }

    @Test
    public void confirm_ticketNotResolved_throwsAndStoresNoRating() {
        Ticket ticket = newTicket();

        assertThrows(InvalidStatusTransitionException.class, () -> ticket.confirm(4));

        assertEquals(TicketStatus.REPORTED, ticket.getStatus());
        assertNull(ticket.getRating());
    }
}