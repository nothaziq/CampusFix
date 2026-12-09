package com.campusfix.entity;

import static org.junit.Assert.assertEquals;

import com.campusfix.exception.ReopenWindowException;
import org.junit.Test;

public class TicketReopenRuleTest {

    private Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    private Ticket resolvedTicket() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.changeStatus(TicketStatus.RESOLVED);
        return ticket;
    }

    @Test
    public void resolvedTicketCanBeReopened() {
        Ticket ticket = resolvedTicket();

        ticket.changeStatus(TicketStatus.REOPENED);

        assertEquals(TicketStatus.REOPENED, ticket.getStatus());
    }

    @Test(expected = ReopenWindowException.class)
    public void inProgressTicketCannotBeReopened() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);

        ticket.changeStatus(TicketStatus.REOPENED);
    }

    @Test(expected = ReopenWindowException.class)
    public void closedTicketStaysClosed() {
        Ticket ticket = resolvedTicket();
        ticket.changeStatus(TicketStatus.CLOSED);

        ticket.changeStatus(TicketStatus.REOPENED);
    }
}