package com.campusfix.dto;

/**
 * One staff member as shown on the admin Users screen and in the assign picker.
 *
 * @param id         the staff member's user id
 * @param fullName   the full name
 * @param email      the login email
 * @param employeeId the university employee number
 * @param department the department name, or null if none
 * @param available  true if tickets may be assigned to them
 * @param active     false once the account is deactivated
 */
public record StaffSummary(
        Long id,
        String fullName,
        String email,
        String employeeId,
        String department,
        boolean available,
        boolean active) {
}
