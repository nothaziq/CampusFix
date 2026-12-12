package com.example.campusfix.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.campusfix.data.model.TicketSummary;

import org.junit.Test;

public class CachedTicketTest {

    private static TicketSummary ticket(TicketSummary.Location location) {
        return new TicketSummary(7, "CF-1007", "Broken lamp", "ASSIGNED", "ELECTRICAL",
                "HIGH", location, "2026-12-12T09:30:00Z");
    }

    @Test
    public void toSummary_afterFrom_keepsEveryField() {
        TicketSummary original = ticket(new TicketSummary.Location("Block B", "2", "B-204"));

        TicketSummary copy = CachedTicket.from(42, original).toSummary();

        assertEquals(7, copy.getId());
        assertEquals("CF-1007", copy.getDisplayId());
        assertEquals("Broken lamp", copy.getTitle());
        assertEquals("ASSIGNED", copy.getStatus());
        assertEquals("ELECTRICAL", copy.getCategory());
        assertEquals("HIGH", copy.getPriority());
        assertEquals("2026-12-12T09:30:00Z", copy.getCreatedAt());
        assertEquals("Block B", copy.getLocation().getBuilding());
        assertEquals("2", copy.getLocation().getFloor());
        assertEquals("B-204", copy.getLocation().getRoom());
    }

    @Test
    public void from_ticketWithoutLocation_toSummaryHasNoLocation() {
        TicketSummary copy = CachedTicket.from(42, ticket(null)).toSummary();

        assertNull(copy.getLocation());
    }

    @Test
    public void from_anyTicket_remembersTheOwner() {
        CachedTicket row = CachedTicket.from(42, ticket(null));

        assertEquals(42, row.ownerId);
    }
}