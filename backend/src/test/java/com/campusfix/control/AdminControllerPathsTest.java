package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.dto.AnalyticsReport;
import com.campusfix.dto.StaffSummary;
import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.event.TicketEvent;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.NotFoundException;
import com.campusfix.exception.ValidationException;
import com.campusfix.repository.DepartmentRepository;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import com.campusfix.security.PasswordHasher;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;

/** The id-based admin operations, analytics and the staff list (white-box paths). */
public class AdminControllerPathsTest {

    private final List<TicketEvent> published = new ArrayList<>();
    private TicketRepository tickets;
    private UserRepository users;
    private AdminController admin;
    private Student student;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);
        admin = new AdminController(tickets, users,
                new TicketEventPublisher(List.of(published::add)),
                mock(DepartmentRepository.class), new PasswordHasher());
        student = new Student("Ayesha Khan", "ayesha@example.edu", "hash", "242001", "BSSE", 5);
    }

    private Ticket underReviewTicket() {
        Ticket ticket = new Ticket(student, "Flickering light", "Tube light flickers",
                new Location("Block A", "2", "204"), Category.ELECTRICAL);
        ticket.changeStatus(TicketStatus.UNDER_REVIEW);
        ticket.drainEvents();
        return ticket;
    }

    private static Staff staff(String name, boolean available) {
        Staff staff = new Staff(name, name.toLowerCase() + "@example.edu", "hash", "E-1", "General");
        staff.setAvailable(available);
        return staff;
    }

    @Test
    public void rejectTicketById_withReason_rejectsSavesAndPublishes() {
        Ticket ticket = underReviewTicket();
        when(tickets.findById(5L)).thenReturn(Optional.of(ticket));

        admin.rejectTicket(5L, "Duplicate of CF-1");

        assertEquals(TicketStatus.REJECTED, ticket.getStatus());
        assertEquals("Duplicate of CF-1", ticket.getRejectionReason());
        verify(tickets).save(ticket);
        assertEquals(TicketStatus.REJECTED, published.get(0).newStatus());
    }

    @Test
    public void rejectTicketById_blankReason_isRefusedBeforeLoadingTheTicket() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> admin.rejectTicket(5L, " "));

        assertEquals("reason", error.getField());
        verify(tickets, never()).findById(any());
    }

    @Test
    public void rejectTicketById_unknownTicket_throwsNotFound() {
        when(tickets.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> admin.rejectTicket(99L, "No such issue"));
    }

    @Test
    public void rejectTicket_nullTicket_isRefused() {
        assertThrows(IllegalArgumentException.class, () -> admin.rejectTicket((Ticket) null, "x"));
    }

    @Test
    public void assignTicketById_noStaffId_isRefused() {
        ValidationException error = assertThrows(ValidationException.class,
                () -> admin.assignTicket(5L, null));

        assertEquals("staffId", error.getField());
    }

    @Test
    public void assignTicketById_userIsNotStaff_throwsNotFound() {
        when(tickets.findById(5L)).thenReturn(Optional.of(underReviewTicket()));
        when(users.findById(7L)).thenReturn(Optional.of(student));

        assertThrows(NotFoundException.class, () -> admin.assignTicket(5L, 7L));
    }

    @Test
    public void assignTicketById_unknownStaff_throwsNotFound() {
        when(tickets.findById(5L)).thenReturn(Optional.of(underReviewTicket()));
        when(users.findById(31L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> admin.assignTicket(5L, 31L));
    }

    @Test
    public void getAnalytics_twoTickets_countsEveryTicket() {
        when(tickets.findAll()).thenReturn(List.of(underReviewTicket(), underReviewTicket()));

        AnalyticsReport report = admin.getAnalytics();

        assertEquals(2, report.totalTickets());
        assertEquals(Long.valueOf(2), report.countsByStatus().get(TicketStatus.UNDER_REVIEW));
        assertEquals(Long.valueOf(2), report.countsByCategory().get(Category.ELECTRICAL));
    }

    @Test
    public void listStaff_mixedUsers_onlyStaffAvailableFirstThenByName() {
        when(users.findAll()).thenReturn(List.of(staff("Zara", true), student,
                staff("Bilal", false), staff("Ali", true)));

        List<String> names = admin.listStaff().stream().map(StaffSummary::fullName).toList();

        assertEquals(List.of("Ali", "Zara", "Bilal"), names);
    }

    @Test
    public void deactivateUser_unknownUser_throwsNotFound() {
        when(users.findById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> admin.deactivateUser(1L, 42L));
    }
}
