package com.campusfix.entity;

import static org.junit.Assert.assertEquals;

import com.campusfix.exception.InvalidStatusTransitionException;
import java.util.List;
import org.junit.Test;

public class TicketTimelineTest {

    private Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    private List<TicketStatus> statusesOf(Ticket ticket) {
        return ticket.getHistory().stream().map(StatusChange::getStatus).toList();
    }

    @Test
    public void newTicket_historyStartsWithReported() {
        Ticket ticket = newTicket();

        assertEquals(List.of(TicketStatus.REPORTED), statusesOf(ticket));
    }

    @Test
    public void changeStatus_eachMove_isRecordedInOrder() {
        Ticket ticket = newTicket();

        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);

        assertEquals(List.of(TicketStatus.REPORTED, TicketStatus.ASSIGNED,
                TicketStatus.IN_PROGRESS), statusesOf(ticket));
    }

    @Test
    public void changeStatus_illegalMove_isNotRecorded() {
        Ticket ticket = newTicket();

        try {
            ticket.changeStatus(TicketStatus.RESOLVED);
        } catch (InvalidStatusTransitionException expected) {
            // the move is refused; the history must stay as it was
        }

        assertEquals(List.of(TicketStatus.REPORTED), statusesOf(ticket));
    }
}