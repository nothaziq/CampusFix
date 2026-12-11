package com.campusfix.dto;

/**
 * Body of POST /api/admin/users: a new staff account created by an admin.
 *
 * @param fullName       the staff member's full name
 * @param email          the login email
 * @param password       the first password, at least 8 characters
 * @param employeeId     the university employee number
 * @param specialization what they work on, for example "Plumbing"
 * @param department     one of Electrical, Plumbing, IT, HVAC, Furniture, Cleaning
 */
public record CreateStaffRequest(
        String fullName,
        String email,
        String password,
        String employeeId,
        String specialization,
        String department) {
}
