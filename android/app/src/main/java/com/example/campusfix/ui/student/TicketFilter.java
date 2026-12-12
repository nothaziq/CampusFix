package com.example.campusfix.ui.student;

import com.example.campusfix.data.model.TicketSummary;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The chips on My Tickets: which ticket statuses each one keeps. */
public enum TicketFilter {

    /** Every ticket, including rejected ones. */
    ALL,
    /** Waiting to be picked up or picked up again. */
    PENDING("REPORTED", "UNDER_REVIEW", "ASSIGNED", "REOPENED"),
    /** Staff are working on it. */
    IN_PROGRESS("IN_PROGRESS"),
    /** Fixed, whether or not the student has confirmed yet. */
    RESOLVED("RESOLVED", "CLOSED");

    private final Set<String> statuses;

    TicketFilter(String... statuses) {
        this.statuses = new HashSet<>(Arrays.asList(statuses));
    }

    /**
     * @param status a ticket status such as "ASSIGNED"; may be null
     * @return true if a ticket in this status is kept by this filter
     */
    public boolean matches(String status) {
        return this == ALL || (status != null && statuses.contains(status));
    }

    /**
     * @param tickets the full list; may be null
     * @return a new list with only the tickets this filter keeps, in the same order
     */
    public List<TicketSummary> apply(List<TicketSummary> tickets) {
        List<TicketSummary> kept = new ArrayList<>();
        if (tickets == null) {
            return kept;
        }
        for (TicketSummary ticket : tickets) {
            if (matches(ticket.getStatus())) {
                kept.add(ticket);
            }
        }
        return kept;
    }
}