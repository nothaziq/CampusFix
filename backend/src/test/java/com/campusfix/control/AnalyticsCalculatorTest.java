package com.campusfix.control;

import static org.junit.Assert.assertEquals;

import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.util.List;
import java.util.Map;
import org.junit.Test;

public class AnalyticsCalculatorTest {

    private final AnalyticsCalculator calculator = new AnalyticsCalculator();

    private static Ticket ticket(Category category) {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        return new Ticket(student, "Issue", "Details",
                new Location("Block A", "2", "204"), category);
    }

    private static Ticket ticketIn(TicketStatus status) {
        Ticket ticket = ticket(Category.PLUMBING);
        ticket.changeStatus(status);
        return ticket;
    }

    @Test
    public void countByStatus_mixedTickets_countsEachStatus() {
        List<Ticket> tickets = List.of(ticket(Category.PLUMBING), ticket(Category.ELECTRICAL),
                ticketIn(TicketStatus.UNDER_REVIEW));

        Map<TicketStatus, Long> counts = calculator.countByStatus(tickets);

        assertEquals(Long.valueOf(2), counts.get(TicketStatus.REPORTED));
        assertEquals(Long.valueOf(1), counts.get(TicketStatus.UNDER_REVIEW));
    }

    @Test
    public void countByStatus_noTickets_everyStatusIsZero() {
        Map<TicketStatus, Long> counts = calculator.countByStatus(List.of());

        assertEquals(TicketStatus.values().length, counts.size());
        assertEquals(Long.valueOf(0), counts.get(TicketStatus.CLOSED));
    }
}
