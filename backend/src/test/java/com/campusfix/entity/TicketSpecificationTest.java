package com.campusfix.entity;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TicketSpecificationTest {

    private Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    @Test(expected = IllegalArgumentException.class)
    public void changeStatus_nullStatus_throwsIllegalArgument() {
        newTicket().changeStatus(null);
    }

    @Test
    public void changeStatus_validMove_statusEqualsRequestedStatus() {
        Ticket ticket = newTicket();

        ticket.changeStatus(TicketStatus.ASSIGNED);

        assertEquals(TicketStatus.ASSIGNED, ticket.getStatus());
    }
}