package com.example.campusfix.ui.staff;

import com.example.campusfix.data.model.TicketSummary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** The rules for the staff queue: most urgent first, and counts per status. */
public final class StaffTicketQueue {

    private StaffTicketQueue() {
    }

    /**
     * Sorts tickets with the most urgent first. The original list is not changed.
     *
     * @param tickets the tickets to sort
     * @return a new list ordered CRITICAL, HIGH, MEDIUM, LOW
     */
    public static List<TicketSummary> sortByPriority(List<TicketSummary> tickets) {
        List<TicketSummary> sorted = new ArrayList<>(tickets);
        Collections.sort(sorted,
                (a, b) -> Integer.compare(rank(b.getPriority()), rank(a.getPriority())));
        return sorted;
    }

    /**
     * Counts the tickets that have one of the given statuses.
     *
     * @param tickets the tickets to look at
     * @param statuses for example "ASSIGNED", "REOPENED"
     * @return how many tickets match
     */
    public static int countWithStatus(List<TicketSummary> tickets, String... statuses) {
        int count = 0;
        for (TicketSummary ticket : tickets) {
            for (String status : statuses) {
                if (status.equalsIgnoreCase(ticket.getStatus())) {
                    count++;
                    break;
                }
            }
        }
        return count;
    }

    private static int rank(String priority) {
        if (priority == null) {
            return 0;
        }
        switch (priority.trim().toUpperCase(Locale.ROOT)) {
            case "CRITICAL":
                return 4;
            case "HIGH":
                return 3;
            case "MEDIUM":
                return 2;
            case "LOW":
                return 1;
            default:
                return 0;
        }
    }
}