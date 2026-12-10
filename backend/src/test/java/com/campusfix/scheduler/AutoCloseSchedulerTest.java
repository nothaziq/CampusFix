package com.campusfix.scheduler;

import static org.junit.Assert.assertEquals;

import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.util.List;
import org.junit.Test;

public class AutoCloseSchedulerTest {

    private Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        return new Ticket(student, "Leaking tap", "Water drips all day",
                new Location("Block A", "2", "204"), Category.PLUMBING);
    }

    private Ticket resolvedTicket() {
        Ticket ticket = newTicket();
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.resolve("Replaced washer");
        return ticket;
    }

    @Test
    public void closesTicketResolvedMoreThan72HoursAgo() {
        Ticket ticket = resolvedTicket();
        AutoCloseScheduler scheduler = new AutoCloseScheduler();

        int closed = scheduler.closeExpired(List.of(ticket), ticket.getResolvedAt().plusHours(73));

        assertEquals(1, closed);
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
    }

    @Test
    public void leavesTicketResolvedLessThan72HoursAgo() {
        Ticket ticket = resolvedTicket();
        AutoCloseScheduler scheduler = new AutoCloseScheduler();

        int closed = scheduler.closeExpired(List.of(ticket), ticket.getResolvedAt().plusHours(71));

        assertEquals(0, closed);
        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
    }

    @Test
    public void ignoresTicketsThatAreNotResolved() {
        Ticket ticket = newTicket();
        AutoCloseScheduler scheduler = new AutoCloseScheduler();

        int closed = scheduler.closeExpired(List.of(ticket),
                java.time.LocalDateTime.now().plusDays(30));

        assertEquals(0, closed);
        assertEquals(TicketStatus.REPORTED, ticket.getStatus());
    }
}