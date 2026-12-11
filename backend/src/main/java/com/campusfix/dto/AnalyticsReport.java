package com.campusfix.dto;

import com.campusfix.entity.Category;
import com.campusfix.entity.TicketStatus;
import java.util.Map;

/**
 * The admin analytics figures.
 *
 * @param totalTickets                    how many tickets exist
 * @param countsByStatus                  tickets per status
 * @param countsByCategory                tickets per category
 * @param averageResolutionHoursByDepartment department name to average hours to resolve
 */
public record AnalyticsReport(
        long totalTickets,
        Map<TicketStatus, Long> countsByStatus,
        Map<Category, Long> countsByCategory,
        Map<String, Double> averageResolutionHoursByDepartment) {
}
