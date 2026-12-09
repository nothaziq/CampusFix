package com.campusfix.entity;

import org.junit.Test;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

public class TicketResolveRuleTest {

    private Ticket inProgressTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        Ticket ticket = new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        return ticket;
    }

    @Test(expected = IllegalArgumentException.class)
    public void resolvingWithoutNoteIsRejected() {
        Ticket ticket = inProgressTicket();

        ticket.changeStatus(TicketStatus.RESOLVED);
    }

    @Test
    public void resolveWithNoteSetsStatusNoteAndTime() {
        Ticket ticket = inProgressTicket();

        ticket.resolve("Replaced the washer");

        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
        assertEquals("Replaced the washer", ticket.getResolutionNote());
        assertNotNull(ticket.getResolvedAt());
    }

    @Test(expected = IllegalArgumentException.class)
    public void blankNoteIsRejected() {
        Ticket ticket = inProgressTicket();

        ticket.resolve("   ");
    }
}