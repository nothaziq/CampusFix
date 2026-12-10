package com.campusfix.control;

import com.campusfix.entity.Department;
import com.campusfix.entity.Staff;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.ToIntFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Chooses the department and the staff member for a ticket. */
public class RoutingController {

    private static final Logger log = LoggerFactory.getLogger(RoutingController.class);

    private final ToIntFunction<Staff> activeTickets;

    /**
     * @param activeTickets returns how many open tickets a staff member currently has
     */
    public RoutingController(ToIntFunction<Staff> activeTickets) {
        this.activeTickets = activeTickets;
    }

    /**
     * Picks the available staff member with the fewest active tickets.
     *
     * @param department the department to choose from
     * @return the chosen staff member, or empty when nobody is available
     */
    public Optional<Staff> selectLeastLoadedStaff(Department department) {
        Optional<Staff> chosen = department.getStaff().stream()
                .filter(Staff::isAvailable)
                .min(Comparator.comparingInt(activeTickets));
        log.debug("Least-loaded staff in {}: {}", department.getName(),
                chosen.isPresent() ? "found" : "none available");
        return chosen;
    }
}