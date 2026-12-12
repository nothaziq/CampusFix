package com.campusfix.scheduler;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.event.TicketEvent;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.repository.TicketRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

public class AutoCloseJobTest {

    private final List<TicketEvent> published = new ArrayList<>();
    private TicketRepository tickets;
    private AutoCloseJob job;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        job = new AutoCloseJob(tickets, new TicketEventPublisher(List.of(published::add)));
    }

    private static Ticket resolvedTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Ticket ticket = new Ticket(student, "Leaking tap", "Water drips",
                new Location("Block A", "2", "204"), Category.PLUMBING);
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.resolve("Replaced washer");
        ticket.drainEvents();
        return ticket;
    }

    @Test
    public void runAt_expiredAndFreshTickets_savesAndAnnouncesOnlyTheClosedOne() {
        Ticket expired = resolvedTicket();
        Ticket fresh = resolvedTicket();
        LocalDateTime now = expired.getResolvedAt().plusHours(73);
        ReflectionTestUtils.setField(fresh, "resolvedAt",
                now.minusHours(1));
        when(tickets.findByStatus(TicketStatus.RESOLVED)).thenReturn(List.of(expired, fresh));

        int closed = job.runAt(now);

        assertEquals(1, closed);
        verify(tickets).save(expired);
        verify(tickets, never()).save(fresh);
        assertEquals(1, published.size());
        assertEquals(TicketStatus.CLOSED, published.get(0).newStatus());
    }

    @Test
    public void runAt_nothingExpired_savesNothing() {
        Ticket fresh = resolvedTicket();
        when(tickets.findByStatus(TicketStatus.RESOLVED)).thenReturn(List.of(fresh));

        assertEquals(0, job.runAt(fresh.getResolvedAt().plusHours(1)));
        verify(tickets, never()).save(any(Ticket.class));
        assertEquals(0, published.size());
    }
}
