package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.dto.CreateStaffRequest;
import com.campusfix.dto.StaffSummary;
import com.campusfix.entity.Department;
import com.campusfix.entity.Staff;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.ValidationException;
import com.campusfix.repository.DepartmentRepository;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import com.campusfix.security.PasswordHasher;
import java.util.List;
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

public class AdminUserManagementTest {

    private static final long ADMIN_ID = 1L;

    private UserRepository users;
    private DepartmentRepository departments;
    private AdminController admin;

    @Before
    public void setUp() {
        users = mock(UserRepository.class);
        departments = mock(DepartmentRepository.class);
        admin = new AdminController(mock(TicketRepository.class), users,
                new TicketEventPublisher(List.of()), departments, new PasswordHasher());
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(departments.save(any(Department.class))).thenAnswer(call -> call.getArgument(0));
    }

    private static CreateStaffRequest request(String email, String password, String department) {
        return new CreateStaffRequest("Bilal Ahmed", email, password, "E-31", "Plumbing",
                department);
    }

    @Test
    public void createStaff_validRequest_savesStaffWithHashedPasswordInDepartment() {
        when(departments.findByNameIgnoreCase("Plumbing")).thenReturn(Optional.empty());

        StaffSummary created =
                admin.createStaff(request("Bilal@Example.edu", "Str0ngPass", "plumbing"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        Staff staff = (Staff) saved.getValue();
        assertEquals("bilal@example.edu", staff.getEmail());
        assertNotEquals("Str0ngPass", staff.getPasswordHash());
        assertEquals("Plumbing", created.department());
        assertEquals("Plumbing", staff.getDepartment().getName());
    }

    @Test
    public void createStaff_emailAlreadyUsed_isRefused() {
        when(users.existsByEmail("bilal@example.edu")).thenReturn(true);

        assertThrows(ValidationException.class,
                () -> admin.createStaff(request("bilal@example.edu", "Str0ngPass", "Plumbing")));
        verify(users, never()).save(any(User.class));
    }

    @Test
    public void createStaff_unknownDepartment_isRefused() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> admin.createStaff(request("bilal@example.edu", "Str0ngPass", "Kitchen")));

        assertEquals("department", error.getField());
    }

    @Test
    public void createStaff_sevenCharacterPassword_isRefused() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> admin.createStaff(request("bilal@example.edu", "Short12", "Plumbing")));

        assertEquals("password", error.getField());
    }

    @Test
    public void deactivateUser_staffMember_isInactiveAndUnavailable() {
        Staff staff = new Staff("Bilal Ahmed", "bilal@example.edu", "hash", "E-31", "Plumbing");
        when(users.findById(31L)).thenReturn(Optional.of(staff));

        admin.deactivateUser(ADMIN_ID, 31L);

        assertFalse(staff.isActive());
        assertFalse(staff.isAvailable());
        verify(users).save(staff);
    }

    @Test
    public void deactivateUser_ownAccount_isRefused() {
        assertThrows(ValidationException.class, () -> admin.deactivateUser(ADMIN_ID, ADMIN_ID));
        verify(users, never()).save(any(User.class));
    }
}
