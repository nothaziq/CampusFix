package com.campusfix.factory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.campusfix.entity.Admin;
import com.campusfix.entity.Role;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.User;
import org.junit.Test;

public class UserFactoryTest {

    private NewUserData sampleData() {
        return new NewUserData("Ayesha Khan", "ayesha@example.edu", "hash123",
                "242001", "BSSE", 5, "E-17", "Plumbing", 1);
    }

    @Test
    public void create_studentRole_returnsStudent() {
        User user = UserFactory.create(Role.STUDENT, sampleData());

        assertTrue(user instanceof Student);
        assertEquals(Role.STUDENT, user.getRole());
        assertEquals("Ayesha Khan", user.getFullName());
        assertEquals("ayesha@example.edu", user.getEmail());
        assertEquals("hash123", user.getPasswordHash());
        assertEquals("242001", ((Student) user).getStudentId());
    }

    @Test
    public void create_staffRole_returnsStaff() {
        User user = UserFactory.create(Role.STAFF, sampleData());

        assertTrue(user instanceof Staff);
        assertEquals(Role.STAFF, user.getRole());
        assertEquals("E-17", ((Staff) user).getEmployeeId());
        assertEquals("Plumbing", ((Staff) user).getSpecialization());
    }

    @Test
    public void create_adminRole_returnsAdmin() {
        User user = UserFactory.create(Role.ADMIN, sampleData());

        assertTrue(user instanceof Admin);
        assertEquals(Role.ADMIN, user.getRole());
        assertEquals(1, ((Admin) user).getAdminLevel());
    }

    @Test(expected = IllegalArgumentException.class)
    public void create_nullRole_throwsIllegalArgumentException() {
        UserFactory.create(null, sampleData());
    }
}