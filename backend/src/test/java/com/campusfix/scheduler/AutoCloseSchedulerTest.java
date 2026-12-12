package com.campusfix.scheduler;

import static org.junit.Assert.assertEquals;

import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.util.List;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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
    @Test
    public void concurrentRunsCloseTheTicketExactlyOnce() throws Exception {
        Ticket ticket = resolvedTicket();
        LocalDateTime later = ticket.getResolvedAt().plusHours(73);
        AutoCloseScheduler scheduler = new AutoCloseScheduler();
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return scheduler.closeExpired(List.of(ticket), later);
            }));
        }
        start.countDown();

        int total = 0;
        for (Future<Integer> result : results) {
            total += result.get();
        }
        pool.shutdown();

        assertEquals(1, total);
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
    }

    @Test
    public void closeExpired_exactly72Hours_closesTheTicket() {
        Ticket ticket = resolvedTicket();

        int closed = new AutoCloseScheduler().closeExpired(List.of(ticket),
                ticket.getResolvedAt().plusHours(72));

        assertEquals(1, closed);
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
    }

    @Test
    public void closeExpired_oneMinuteBefore72Hours_leavesTheTicketResolved() {
        Ticket ticket = resolvedTicket();

        int closed = new AutoCloseScheduler().closeExpired(List.of(ticket),
                ticket.getResolvedAt().plusHours(72).minusMinutes(1));

        assertEquals(0, closed);
        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
    }

    @Test
    public void closeExpired_oneMinuteAfter72Hours_closesTheTicket() {
        Ticket ticket = resolvedTicket();

        int closed = new AutoCloseScheduler().closeExpired(List.of(ticket),
                ticket.getResolvedAt().plusHours(72).plusMinutes(1));

        assertEquals(1, closed);
    }

    @Test
    public void closeExpired_reopenedTicketPast72Hours_staysReopened() {
        Ticket ticket = resolvedTicket();
        LocalDateTime resolvedAt = ticket.getResolvedAt();
        ticket.changeStatus(TicketStatus.REOPENED);

        int closed = new AutoCloseScheduler().closeExpired(List.of(ticket),
                resolvedAt.plusHours(100));

        assertEquals(0, closed);
        assertEquals(TicketStatus.REOPENED, ticket.getStatus());
    }

    @Test
    public void closeExpired_mixedTickets_closesOnlyTheExpiredOnes() {
        Ticket expired = resolvedTicket();
        Ticket fresh = resolvedTicket();
        Ticket open = newTicket();
        LocalDateTime now = expired.getResolvedAt().plusHours(80);
        ReflectionTestUtils.setField(fresh, "resolvedAt",
                now.minusHours(10));

        int closed = new AutoCloseScheduler().closeExpired(List.of(expired, fresh, open), now);

        assertEquals(1, closed);
        assertEquals(TicketStatus.CLOSED, expired.getStatus());
        assertEquals(TicketStatus.RESOLVED, fresh.getStatus());
        assertEquals(TicketStatus.REPORTED, open.getStatus());
    }

    @Test
    public void closeExpired_noTickets_closesNothing() {
        assertEquals(0, new AutoCloseScheduler().closeExpired(List.of(), LocalDateTime.now()));
    }
}
