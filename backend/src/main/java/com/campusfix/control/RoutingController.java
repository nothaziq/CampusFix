package com.campusfix.control;

import com.campusfix.entity.Category;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import com.campusfix.entity.Department;
import com.campusfix.entity.Staff;
import java.util.Comparator;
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