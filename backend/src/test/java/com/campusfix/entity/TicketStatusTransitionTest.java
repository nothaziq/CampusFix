package com.campusfix.entity;

import com.campusfix.exception.InvalidStatusTransitionException;
import org.junit.Test;

public class TicketStatusTransitionTest {

    private Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    @Test(expected = InvalidStatusTransitionException.class)
    public void reportedTicketCannotJumpToResolved() {
        Ticket ticket = newTicket();

        ticket.changeStatus(TicketStatus.RESOLVED);
    }
}