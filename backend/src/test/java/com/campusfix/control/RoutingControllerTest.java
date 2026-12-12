package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.campusfix.entity.Category;
import com.campusfix.entity.Department;
import com.campusfix.entity.Location;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.util.List;
import org.junit.Test;

public class RoutingControllerTest {

    @Test
    public void selectsAvailableStaffWithFewestActiveTickets() {
        Staff busy = staff("Busy", true);
        Staff free = staff("Free", true);
        Department electrical = department("Electrical", busy, free);
        RoutingController routing = new RoutingController(s -> s == busy ? 5 : 1);

        assertSame(free, routing.selectLeastLoadedStaff(electrical).orElseThrow());
    }

    @Test
    public void skipsUnavailableStaffAndReturnsEmptyWhenNobodyIsAvailable() {
        Staff off = staff("Off", false);
        Department plumbing = department("Plumbing", off);
        RoutingController routing = new RoutingController(s -> 0);

        assertTrue(routing.selectLeastLoadedStaff(plumbing).isEmpty());
    }

    @Test
    public void mapsCategoryToDepartmentByName() {
        Department electrical = department("Electrical");
        Department plumbing = department("Plumbing");
        RoutingController routing = new RoutingController(s -> 0);

        assertSame(plumbing,
                routing.findDepartment(Category.PLUMBING, List.of(electrical, plumbing)).orElseThrow());
        assertTrue(routing.findDepartment(Category.SECURITY, List.of(electrical, plumbing)).isEmpty());
    }

    @Test
    public void routeTicket_departmentAndStaffAvailable_ticketIsAssignedToLeastLoaded() {
        Staff busy = staff("Busy", true);
        Staff free = staff("Free", true);
        Department plumbing = department("Plumbing", busy, free);
        RoutingController routing = new RoutingController(s -> s == busy ? 5 : 1);
        Ticket ticket = newTicket(Category.PLUMBING);

        assertTrue(routing.routeTicket(ticket, List.of(plumbing)));

        assertEquals(TicketStatus.ASSIGNED, ticket.getStatus());
        assertSame(free, ticket.getAssignee());
        assertSame(plumbing, ticket.getDepartment());
    }

    @Test
    public void routeTicket_categoryHasNoDepartment_returnsFalseAndTicketStaysReported() {
        RoutingController routing = new RoutingController(s -> 0);
        Ticket ticket = newTicket(Category.SECURITY);

        assertFalse(routing.routeTicket(ticket, List.of(department("Plumbing", staff("A", true)))));

        assertEquals(TicketStatus.REPORTED, ticket.getStatus());
    }

    @Test
    public void routeTicket_nobodyAvailable_returnsFalseAndTicketStaysReported() {
        RoutingController routing = new RoutingController(s -> 0);
        Ticket ticket = newTicket(Category.PLUMBING);
        Department plumbing = department("Plumbing", staff("Off", false));

        assertFalse(routing.routeTicket(ticket, List.of(plumbing)));

        assertEquals(TicketStatus.REPORTED, ticket.getStatus());
    }

    @Test(expected = IllegalArgumentException.class)
    public void routeTicket_nullTicket_throws() {
        new RoutingController(s -> 0).routeTicket(null, List.of());
    }

    private static Ticket newTicket(Category category) {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        return new Ticket(student, "Leaking tap", "Water drips all day",
                new Location("Block A", "2", "204"), category);
    }

    private static Staff staff(String name, boolean available) {
        Staff s = new Staff(name, name.toLowerCase() + "@example.edu", "hash", "E-1", "general");
        s.setAvailable(available);
        return s;
    }

    private static Department department(String name, Staff... members) {
        Department d = new Department(name, name.toLowerCase() + "@example.edu");
        for (Staff s : members) {
            d.addStaff(s);
        }
        return d;
    }
}