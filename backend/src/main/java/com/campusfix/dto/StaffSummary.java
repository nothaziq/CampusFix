package com.campusfix.dto;

/** One staff member as shown on the admin Users screen and in the assign picker. */
public record StaffSummary(
        Long id,
        String fullName,
        String email,
        String employeeId,
        String department,
        boolean available,
        boolean active) {
}
