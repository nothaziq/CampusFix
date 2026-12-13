package com.campusfix.entity;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Type of campus issue, and the department that handles it. */
public enum Category {
    ELECTRICAL("Electrical"),
    PLUMBING("Plumbing"),
    NETWORK_IT("IT"),
    HVAC("HVAC"),
    FURNITURE("Furniture"),
    CLEANING("Cleaning"),
    SECURITY(null),
    OTHER(null);

    private final String departmentName;

    Category(String departmentName) {
        this.departmentName = departmentName;
    }

    /**
     * The department that handles this category. SECURITY and OTHER have none, so their
     * tickets always go to an admin for review.
     *
     * @return the department name, or empty if no department handles this category
     */
    public Optional<String> departmentName() {
        return Optional.ofNullable(departmentName);
    }

    /**
     * Every department name a category maps to. Staff must belong to one of them, or routing
     * can never send them a ticket.
     *
     * @return the names, sorted
     */
    public static Set<String> departmentNames() {
        return Arrays.stream(values())
                .map(Category::departmentName)
                .flatMap(Optional::stream)
                .collect(Collectors.toCollection(TreeSet::new));
    }
}
