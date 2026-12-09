package com.campusfix.factory;

/**
 * Values needed to create any kind of user.
 * Fields that do not apply to a role are ignored by {@link UserFactory}.
 *
 * @param fullName       the user's full name
 * @param email          the login email
 * @param passwordHash   the already hashed password
 * @param studentId      student only
 * @param program        student only
 * @param semester       student only
 * @param employeeId     staff only
 * @param specialization staff only
 * @param adminLevel     admin only
 */
public record NewUserData(
        String fullName,
        String email,
        String passwordHash,
        String studentId,
        String program,
        int semester,
        String employeeId,
        String specialization,
        int adminLevel) {
}