package com.campusfix.control;

import static org.junit.Assert.assertEquals;

import com.campusfix.entity.Category;
import com.campusfix.entity.Department;
import com.campusfix.entity.Location;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

public class AnalyticsCalculatorTest {

    private final AnalyticsCalculator calculator = new AnalyticsCalculator();

    private static Ticket ticket(Category category) {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        return new Ticket(student, "Issue", "Details",
                new Location("Block A", "2", "204"), category);
    }

    private static Ticket ticketIn(TicketStatus status) {
        Ticket ticket = ticket(Category.PLUMBING);
        ticket.changeStatus(status);
        return ticket;
    }

    @Test
    public void countByStatus_mixedTickets_countsEachStatus() {
        List<Ticket> tickets = List.of(ticket(Category.PLUMBING), ticket(Category.ELECTRICAL),
                ticketIn(TicketStatus.UNDER_REVIEW));

        Map<TicketStatus, Long> counts = calculator.countByStatus(tickets);

        assertEquals(Long.valueOf(2), counts.get(TicketStatus.REPORTED));
        assertEquals(Long.valueOf(1), counts.get(TicketStatus.UNDER_REVIEW));
    }

    @Test
    public void countByStatus_noTickets_everyStatusIsZero() {
        Map<TicketStatus, Long> counts = calculator.countByStatus(List.of());

        assertEquals(TicketStatus.values().length, counts.size());
        assertEquals(Long.valueOf(0), counts.get(TicketStatus.CLOSED));
    }

    /** A ticket resolved by a staff member of the given department after the given hours. */
    private static Ticket resolvedAfterHours(Department department, long hours) {
        Ticket ticket = ticket(Category.ELECTRICAL);
        Staff staff = new Staff("Bilal Ahmed", "bilal@example.edu", "hash", "E-31", "General");
        department.addStaff(staff);
        ticket.assignTo(staff);
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.resolve("Fixed");
        ReflectionTestUtils.setField(ticket, "createdAt",
                ticket.getResolvedAt().minusHours(hours));
        return ticket;
    }

    @Test
    public void countByCategory_mixedTickets_countsEachCategory() {
        List<Ticket> tickets = List.of(ticket(Category.PLUMBING), ticket(Category.PLUMBING),
                ticket(Category.NETWORK_IT));

        Map<Category, Long> counts = calculator.countByCategory(tickets);

        assertEquals(Long.valueOf(2), counts.get(Category.PLUMBING));
        assertEquals(Long.valueOf(1), counts.get(Category.NETWORK_IT));
        assertEquals(Long.valueOf(0), counts.get(Category.HVAC));
    }

    @Test
    public void averageResolutionHours_twoResolvedTickets_averagesPerDepartment() {
        Department electrical = new Department("Electrical", "electrical@example.edu");
        List<Ticket> tickets = List.of(resolvedAfterHours(electrical, 2),
                resolvedAfterHours(electrical, 5), ticket(Category.PLUMBING));

        Map<String, Double> hours = calculator.averageResolutionHoursByDepartment(tickets);

        assertEquals(1, hours.size());
        assertEquals(3.5, hours.get("Electrical"), 0.001);
    }

    @Test
    public void averageResolutionHours_noResolvedTickets_isEmpty() {
        Map<String, Double> hours =
                calculator.averageResolutionHoursByDepartment(List.of(ticket(Category.HVAC)));

        assertEquals(0, hours.size());
    }

    @Test
    public void countByCategory_ticketWithoutCategory_isLeftOut() {
        Map<Category, Long> counts = calculator.countByCategory(
                List.of(ticket(null), ticket(Category.SECURITY)));

        long total = counts.values().stream().mapToLong(Long::longValue).sum();
        assertEquals(1, total);
        assertEquals(Long.valueOf(1), counts.get(Category.SECURITY));
    }

    @Test
    public void countByStatus_everyStatus_isCountedSeparately() {
        Ticket reopened = resolvedAfterHours(new Department("IT", "it@example.edu"), 1);
        reopened.changeStatus(TicketStatus.REOPENED);
        Ticket closed = resolvedAfterHours(new Department("HVAC", "hvac@example.edu"), 1);
        closed.changeStatus(TicketStatus.CLOSED);

        Map<TicketStatus, Long> counts = calculator.countByStatus(List.of(reopened, closed,
                ticketIn(TicketStatus.ASSIGNED)));

        assertEquals(Long.valueOf(1), counts.get(TicketStatus.REOPENED));
        assertEquals(Long.valueOf(1), counts.get(TicketStatus.CLOSED));
        assertEquals(Long.valueOf(1), counts.get(TicketStatus.ASSIGNED));
        assertEquals(Long.valueOf(0), counts.get(TicketStatus.RESOLVED));
    }

    @Test
    public void averageResolutionHours_ticketDepartmentWinsOverAssigneeDepartment() {
        Ticket ticket = resolvedAfterHours(new Department("Electrical", "e@example.edu"), 4);
        ticket.setDepartment(new Department("Plumbing", "p@example.edu"));

        Map<String, Double> hours =
                calculator.averageResolutionHoursByDepartment(List.of(ticket));

        assertEquals(Map.of("Plumbing", 4.0), hours);
    }

    @Test
    public void averageResolutionHours_resolvedTicketWithoutAnyDepartment_isLeftOut() {
        Ticket ticket = ticket(Category.OTHER);
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.resolve("Done");

        assertEquals(0, calculator.averageResolutionHoursByDepartment(List.of(ticket)).size());
    }

    @Test
    public void averageResolutionHours_twoDepartments_areSortedByName() {
        List<Ticket> tickets = List.of(
                resolvedAfterHours(new Department("Plumbing", "p@example.edu"), 1),
                resolvedAfterHours(new Department("Cleaning", "c@example.edu"), 2));

        Map<String, Double> hours = calculator.averageResolutionHoursByDepartment(tickets);

        assertEquals(List.of("Cleaning", "Plumbing"), List.copyOf(hours.keySet()));
    }

    @Test
    public void averageResolutionHours_twentyMinutes_isRoundedToOneDecimal() {
        Ticket ticket = resolvedAfterHours(new Department("IT", "it@example.edu"), 0);
        ReflectionTestUtils.setField(ticket, "createdAt", ticket.getResolvedAt().minusMinutes(20));

        Map<String, Double> hours =
                calculator.averageResolutionHoursByDepartment(List.of(ticket));

        assertEquals(0.3, hours.get("IT"), 0.0001);
    }
}
