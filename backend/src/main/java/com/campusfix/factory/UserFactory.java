package com.campusfix.factory;

import com.campusfix.entity.Admin;
import com.campusfix.entity.Role;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.User;

/**
 * Creates the right kind of {@link User} for a role (Factory pattern).
 * Callers never choose the concrete class themselves.
 */
public final class UserFactory {

    private UserFactory() {
    }

    /**
     * Creates a user of the kind that matches the role.
     *
     * @param role the role of the new user, must not be null
     * @param data the values for the new user
     * @return a Student, Staff or Admin
     * @throws IllegalArgumentException if the role is null
     */
    public static User create(Role role, NewUserData data) {
        if (role == null) {
            throw new IllegalArgumentException("Role must not be null");
        }
        return switch (role) {
            case STUDENT -> new Student(data.fullName(), data.email(), data.passwordHash(),
                    data.studentId(), data.program(), data.semester());
            case STAFF -> new Staff(data.fullName(), data.email(), data.passwordHash(),
                    data.employeeId(), data.specialization());
            case ADMIN -> new Admin(data.fullName(), data.email(), data.passwordHash(),
                    data.adminLevel());
        };
    }
}