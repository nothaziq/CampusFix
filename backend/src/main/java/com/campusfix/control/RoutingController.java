package com.campusfix.control;

import com.campusfix.entity.Category;
import com.campusfix.entity.Department;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.ToIntFunction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Chooses the department and the staff member for a ticket. */
public class RoutingController {

    private static final Logger log = LoggerFactory.getLogger(RoutingController.class);
    private static final Map<Category, String> DEPARTMENT_NAMES = new EnumMap<>(Category.class);

    static {
        DEPARTMENT_NAMES.put(Category.ELECTRICAL, "Electrical");
        DEPARTMENT_NAMES.put(Category.PLUMBING, "Plumbing");
        DEPARTMENT_NAMES.put(Category.NETWORK_IT, "IT");
        DEPARTMENT_NAMES.put(Category.HVAC, "HVAC");
        DEPARTMENT_NAMES.put(Category.FURNITURE, "Furniture");
        DEPARTMENT_NAMES.put(Category.CLEANING, "Cleaning");
    }

    /**
     * The department names routing knows about. Staff must belong to one of them, or
     * routing can never send them a ticket.
     *
     * @return the names, sorted
     */
    public static Set<String> departmentNames() {
        return new TreeSet<>(DEPARTMENT_NAMES.values());
    }

    private final ToIntFunction<Staff> activeTickets;

    /**
     * @param activeTickets returns how many open tickets a staff member currently has
     */
    public RoutingController(ToIntFunction<Staff> activeTickets) {
        this.activeTickets = activeTickets;
    }

    /**
     * Routes a ticket to the department for its category and assigns the available staff
     * member with the fewest active tickets.
     *
     * <p>Precondition: the ticket is not null and is REPORTED.
     * <p>Postcondition: when true is returned, the ticket is ASSIGNED and has both a
     * department and an assignee. When false is returned, the ticket is unchanged.
     *
     * @param ticket      the ticket to route
     * @param departments all departments
     * @return true if the ticket was routed; false if its category has no department or
     *         nobody in the department is available
     * @throws IllegalArgumentException if the ticket is null
     */
    public boolean routeTicket(Ticket ticket, List<Department> departments) {
        if (ticket == null) {
            throw new IllegalArgumentException("ticket must not be null");
        }
        Optional<Department> department = findDepartment(ticket.getCategory(), departments);
        if (department.isEmpty()) {
            log.info("No department for category {}", ticket.getCategory());
            return false;
        }
        Optional<Staff> staff = selectLeastLoadedStaff(department.get());
        if (staff.isEmpty()) {
            return false;
        }
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.setDepartment(department.get());
        ticket.assignTo(staff.get());
        log.info("Ticket {} routed to {}", ticket.getTicketId(), department.get().getName());
        return true;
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

    /**
     * Finds the department that handles a category.
     *
     * @param category    the ticket category
     * @param departments all departments
     * @return the matching department, or empty for categories with no department
     */
    public Optional<Department> findDepartment(Category category, List<Department> departments) {
        String name = DEPARTMENT_NAMES.get(category);
        if (name == null) {
            return Optional.empty();
        }
        return departments.stream()
                .filter(d -> name.equalsIgnoreCase(d.getName()))
                .findFirst();
    }
}