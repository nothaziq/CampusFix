package com.campusfix.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.campusfix.event.TicketEvent;
import java.util.List;
import org.junit.Test;

public class TicketEventRecordingTest {

    private Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        return new Ticket(student, "Leaking tap", "Water drips all day",
                new Location("Block A", "2", "204"), Category.PLUMBING);
    }

    @Test
    public void changeStatus_twoChanges_recordsTwoEventsInOrder() {
        Ticket ticket = newTicket();

        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        List<TicketEvent> events = ticket.drainEvents();

        assertEquals(2, events.size());
        assertEquals(TicketStatus.REPORTED, events.get(0).oldStatus());
        assertEquals(TicketStatus.IN_PROGRESS, events.get(1).newStatus());
    }

    @Test
    public void drainEvents_calledTwice_secondCallIsEmpty() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.UNDER_REVIEW);

        ticket.drainEvents();

        assertTrue(ticket.drainEvents().isEmpty());
    }

    @Test
    public void changeStatus_refusedMove_recordsNoEvent() {
        Ticket ticket = newTicket();

        try {
            ticket.changeStatus(TicketStatus.CLOSED);
        } catch (RuntimeException expected) {
            // REPORTED to CLOSED is not allowed
        }

        assertTrue(ticket.drainEvents().isEmpty());
    }
}
