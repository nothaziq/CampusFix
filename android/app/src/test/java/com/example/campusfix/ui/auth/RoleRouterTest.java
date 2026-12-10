package com.example.campusfix.ui.auth;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RoleRouterTest {

    @Test
    public void destinationFor_student_returnsStudent() {
        assertEquals(RoleRouter.Destination.STUDENT, RoleRouter.destinationFor("STUDENT"));
    }

    @Test
    public void destinationFor_lowerCaseStudent_returnsStudent() {
        assertEquals(RoleRouter.Destination.STUDENT, RoleRouter.destinationFor("student"));
    }

    @Test
    public void destinationFor_staff_returnsStaff() {
        assertEquals(RoleRouter.Destination.STAFF, RoleRouter.destinationFor("STAFF"));
    }

    @Test
    public void destinationFor_admin_returnsAdmin() {
        assertEquals(RoleRouter.Destination.ADMIN, RoleRouter.destinationFor("ADMIN"));
    }

    @Test
    public void destinationFor_null_returnsUnknown() {
        assertEquals(RoleRouter.Destination.UNKNOWN, RoleRouter.destinationFor(null));
    }

    @Test
    public void destinationFor_unlistedRole_returnsUnknown() {
        assertEquals(RoleRouter.Destination.UNKNOWN, RoleRouter.destinationFor("JANITOR"));
    }
}