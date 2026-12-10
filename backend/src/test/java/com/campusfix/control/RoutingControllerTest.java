package com.campusfix.control;

import com.campusfix.entity.Category;
import java.util.List;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.campusfix.entity.Department;
import com.campusfix.entity.Staff;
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