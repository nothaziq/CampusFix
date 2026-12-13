package com.example.campusfix.data.model;

import java.util.Collections;
import java.util.Map;

/** The body of GET /api/admin/analytics, as described in docs/api-contract.md. */
public class AnalyticsReport {

    private long totalTickets;
    private Map<String, Long> countsByStatus;
    private Map<String, Long> countsByCategory;
    private Map<String, Double> averageResolutionHoursByDepartment;

    public long getTotalTickets() { return totalTickets; }

    /** @return tickets per status; never null */
    public Map<String, Long> getCountsByStatus() {
        return countsByStatus == null ? Collections.emptyMap() : countsByStatus;
    }

    /** @return tickets per category; never null */
    public Map<String, Long> getCountsByCategory() {
        return countsByCategory == null ? Collections.emptyMap() : countsByCategory;
    }

    /** @return department name to average hours to resolve; never null */
    public Map<String, Double> getAverageResolutionHoursByDepartment() {
        return averageResolutionHoursByDepartment == null
                ? Collections.emptyMap() : averageResolutionHoursByDepartment;
    }
}