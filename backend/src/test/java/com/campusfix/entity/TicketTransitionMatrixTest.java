package com.campusfix.entity;

import static com.campusfix.entity.TicketStatus.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.campusfix.exception.InvalidStatusTransitionException;
import com.campusfix.exception.ReopenWindowException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

@RunWith(Parameterized.class)
public class TicketTransitionMatrixTest {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED = Map.of(
            REPORTED, EnumSet.of(ASSIGNED, UNDER_REVIEW),
            UNDER_REVIEW, EnumSet.of(ASSIGNED, REJECTED),
            ASSIGNED, EnumSet.of(IN_PROGRESS),
            IN_PROGRESS, EnumSet.of(RESOLVED),
            RESOLVED, EnumSet.of(CLOSED, REOPENED),
            REOPENED, EnumSet.of(IN_PROGRESS),
            CLOSED, EnumSet.noneOf(TicketStatus.class),
            REJECTED, EnumSet.noneOf(TicketStatus.class));

    private final TicketStatus from;
    private final TicketStatus to;

    public TicketTransitionMatrixTest(TicketStatus from, TicketStatus to) {
        this.from = from;
        this.to = to;
    }

    /** Every pair except IN_PROGRESS to RESOLVED, which also needs a note and has its own test. */
    @Parameters(name = "{0} -> {1}")
    public static Collection<Object[]> pairs() {
        List<Object[]> pairs = new ArrayList<>();
        for (TicketStatus a : TicketStatus.values()) {
            for (TicketStatus b : TicketStatus.values()) {
                if (a == IN_PROGRESS && b == RESOLVED) {
                    continue;
                }
                pairs.add(new Object[] {a, b});
            }
        }
        return pairs;
    }

    private static Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    private static void toResolved(Ticket ticket) {
        ticket.changeStatus(ASSIGNED);
        ticket.changeStatus(IN_PROGRESS);
        ticket.resolve("replaced the washer");
    }

    private static Ticket ticketIn(TicketStatus status) {
        Ticket ticket = newTicket();
        switch (status) {
            case UNDER_REVIEW:
                ticket.changeStatus(UNDER_REVIEW);
                break;
            case ASSIGNED:
                ticket.changeStatus(ASSIGNED);
                break;
            case IN_PROGRESS:
                ticket.changeStatus(ASSIGNED);
                ticket.changeStatus(IN_PROGRESS);
                break;
            case RESOLVED:
                toResolved(ticket);
                break;
            case CLOSED:
                toResolved(ticket);
                ticket.confirm(5);
                break;
            case REOPENED:
                toResolved(ticket);
                ticket.changeStatus(REOPENED);
                break;
            case REJECTED:
                ticket.changeStatus(UNDER_REVIEW);
                ticket.reject("duplicate report");
                break;
            default:
                break;
        }
        return ticket;
    }

    private void assertNothingChanged(Ticket ticket, int historyBefore) {
        assertEquals(from, ticket.getStatus());
        assertEquals(historyBefore, ticket.getHistory().size());
        assertTrue(ticket.drainEvents().isEmpty());
    }

    @Test
    public void changeStatus_followsTheLifeCycleTable() {
        Ticket ticket = ticketIn(from);
        ticket.drainEvents();
        int historyBefore = ticket.getHistory().size();

        if (to == REOPENED && from != RESOLVED) {
            assertThrows(ReopenWindowException.class, () -> ticket.changeStatus(to));
            assertNothingChanged(ticket, historyBefore);
        } else if (ALLOWED.get(from).contains(to)) {
            ticket.changeStatus(to);
            assertEquals(to, ticket.getStatus());
            assertEquals(historyBefore + 1, ticket.getHistory().size());
            assertEquals(1, ticket.drainEvents().size());
        } else {
            assertThrows(InvalidStatusTransitionException.class,
                    () -> ticket.changeStatus(to));
            assertNothingChanged(ticket, historyBefore);
        }
    }
}