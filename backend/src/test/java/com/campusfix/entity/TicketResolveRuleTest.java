package com.campusfix.entity;

import org.junit.Test;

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
}