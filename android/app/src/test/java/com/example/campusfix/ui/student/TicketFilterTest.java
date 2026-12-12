package com.example.campusfix.ui.student;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.campusfix.data.model.TicketSummary;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class TicketFilterTest {

    private static TicketSummary ticket(long id, String status) {
        return new TicketSummary(id, "CF-" + id, "Title", status, "OTHER", "LOW", null, null);
    }

    private final List<TicketSummary> all = Arrays.asList(
            ticket(1, "REPORTED"), ticket(2, "UNDER_REVIEW"), ticket(3, "ASSIGNED"),
            ticket(4, "IN_PROGRESS"), ticket(5, "RESOLVED"), ticket(6, "CLOSED"),
            ticket(7, "REOPENED"), ticket(8, "REJECTED"));

    @Test
    public void all_keepsEveryTicketIncludingRejected() {
        assertEquals(8, TicketFilter.ALL.apply(all).size());
    }

    @Test
    public void pending_keepsReportedUnderReviewAssignedAndReopened() {
        List<TicketSummary> kept = TicketFilter.PENDING.apply(all);

        assertEquals(4, kept.size());
        assertEquals(1, kept.get(0).getId());
        assertEquals(7, kept.get(3).getId());
    }

    @Test
    public void inProgress_keepsOnlyInProgress() {
        List<TicketSummary> kept = TicketFilter.IN_PROGRESS.apply(all);

        assertEquals(1, kept.size());
        assertEquals(4, kept.get(0).getId());
    }

    @Test
    public void resolved_keepsResolvedAndClosed() {
        assertEquals(2, TicketFilter.RESOLVED.apply(all).size());
    }

    @Test
    public void apply_nullList_returnsEmptyList() {
        assertTrue(TicketFilter.ALL.apply(null).isEmpty());
    }

    @Test
    public void matches_nullStatus_isKeptOnlyByAll() {
        assertTrue(TicketFilter.ALL.matches(null));
        assertFalse(TicketFilter.PENDING.matches(null));
    }
}