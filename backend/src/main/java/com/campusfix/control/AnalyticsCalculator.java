package com.campusfix.control;

import com.campusfix.entity.Category;
import com.campusfix.entity.Department;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Turns a list of tickets into the figures on the admin analytics screen. It only reads the
 * tickets, so it needs no database and is tested with plain objects.
 */
public class AnalyticsCalculator {

    private static final double MINUTES_PER_HOUR = 60.0;
    private static final double ROUND_TO_ONE_DECIMAL = 10.0;

    /**
     * Counts tickets per status. Every status is present, with 0 when no ticket has it.
     *
     * @param tickets the tickets to count
     * @return status to number of tickets, in life-cycle order
     */
    public Map<TicketStatus, Long> countByStatus(Collection<Ticket> tickets) {
        return countBy(tickets, Ticket::getStatus, TicketStatus.class);
    }

    /**
     * Counts tickets per category. Every category is present, with 0 when no ticket has it.
     * Tickets without a category are left out.
     *
     * @param tickets the tickets to count
     * @return category to number of tickets
     */
    public Map<Category, Long> countByCategory(Collection<Ticket> tickets) {
        return countBy(tickets, Ticket::getCategory, Category.class);
    }

    /**
     * Average time from report to resolution, per department, in hours rounded to one
     * decimal. Only resolved tickets with a known department count. The department is the
     * ticket's own, or else its assignee's.
     *
     * @param tickets the tickets to look at
     * @return department name to average hours, sorted by name
     */
    public Map<String, Double> averageResolutionHoursByDepartment(Collection<Ticket> tickets) {
        return tickets.stream()
                .filter(ticket -> ticket.getResolvedAt() != null && ticket.getCreatedAt() != null)
                .filter(ticket -> departmentOf(ticket) != null)
                .collect(Collectors.groupingBy(ticket -> departmentOf(ticket).getName(),
                        TreeMap::new,
                        Collectors.averagingDouble(AnalyticsCalculator::resolutionHours)))
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> round(entry.getValue()),
                        (first, second) -> first, TreeMap::new));
    }

    private static <K extends Enum<K>> Map<K, Long> countBy(Collection<Ticket> tickets,
            Function<Ticket, K> key, Class<K> type) {
        Map<K, Long> counts = new EnumMap<>(type);
        Arrays.stream(type.getEnumConstants()).forEach(value -> counts.put(value, 0L));
        tickets.stream()
                .map(key)
                .filter(Objects::nonNull)
                .forEach(value -> counts.merge(value, 1L, Long::sum));
        return counts;
    }

    private static Department departmentOf(Ticket ticket) {
        if (ticket.getDepartment() != null) {
            return ticket.getDepartment();
        }
        return ticket.getAssignee() == null ? null : ticket.getAssignee().getDepartment();
    }

    private static double resolutionHours(Ticket ticket) {
        return Duration.between(ticket.getCreatedAt(), ticket.getResolvedAt()).toMinutes()
                / MINUTES_PER_HOUR;
    }

    private static double round(double hours) {
        return Math.round(hours * ROUND_TO_ONE_DECIMAL) / ROUND_TO_ONE_DECIMAL;
    }
}
