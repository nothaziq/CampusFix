package com.example.campusfix.ui.admin;

import com.example.campusfix.data.model.TicketSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The numbers shown on the admin overview: totals and a row for each department. */
public final class AdminOverview {

    /** One department row: how many of its tickets are still open and how many are done. */
    public static final class DepartmentRow {
        public final String category;
        public final int open;
        public final int resolved;

        DepartmentRow(String category, int open, int resolved) {
            this.category = category;
            this.open = open;
            this.resolved = resolved;
        }
    }

    private AdminOverview() {
    }

    /** @return how many tickets there are in total */
    public static int total(List<TicketSummary> tickets) {
        return tickets.size();
    }

    /** @return how many tickets wait for an admin to review them */
    public static int pendingReview(List<TicketSummary> tickets) {
        return count(tickets, "UNDER_REVIEW");
    }

    /** @return how many tickets are given to staff and not finished yet */
    public static int assigned(List<TicketSummary> tickets) {
        return count(tickets, "ASSIGNED", "IN_PROGRESS", "REOPENED");
    }

    /** @return how many tickets staff have fixed, including closed ones */
    public static int resolved(List<TicketSummary> tickets) {
        return count(tickets, "RESOLVED", "CLOSED");
    }

    /**
     * Picks the tickets that wait for an admin to review them.
     *
     * @param tickets all tickets
     * @return only the tickets in UNDER_REVIEW, in the same order
     */
    public static List<TicketSummary> reviewQueue(List<TicketSummary> tickets) {
        List<TicketSummary> queue = new ArrayList<>();
        for (TicketSummary ticket : tickets) {
            if ("UNDER_REVIEW".equalsIgnoreCase(ticket.getStatus())) {
                queue.add(ticket);
            }
        }
        return queue;
    }

    /**
     * Groups the tickets by category, one row for each, ordered by category name.
     *
     * @param tickets the tickets to group
     * @return one row per category that has at least one ticket
     */
    public static List<DepartmentRow> byCategory(List<TicketSummary> tickets) {
        Map<String, int[]> counts = new TreeMap<>();
        for (TicketSummary ticket : tickets) {
            String category = ticket.getCategory() == null ? "OTHER" : ticket.getCategory();
            int[] pair = counts.get(category);
            if (pair == null) {
                pair = new int[2];
                counts.put(category, pair);
            }
            if (isFinished(ticket.getStatus())) {
                pair[1]++;
            } else if (!"REJECTED".equalsIgnoreCase(ticket.getStatus())) {
                pair[0]++;
            }
        }
        List<DepartmentRow> rows = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : counts.entrySet()) {
            rows.add(new DepartmentRow(entry.getKey(), entry.getValue()[0],
                    entry.getValue()[1]));
        }
        return rows;
    }

    private static boolean isFinished(String status) {
        return "RESOLVED".equalsIgnoreCase(status) || "CLOSED".equalsIgnoreCase(status);
    }

    private static int count(List<TicketSummary> tickets, String... statuses) {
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
}