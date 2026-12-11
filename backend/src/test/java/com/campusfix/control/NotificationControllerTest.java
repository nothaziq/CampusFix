package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.campusfix.entity.Admin;
import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.event.TicketEvent;
import com.campusfix.gateway.NotificationGateway;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

public class NotificationControllerTest {

    private static final long TICKET_ID = 12L;

    private final List<String> pushedTo = new ArrayList<>();
    private TicketRepository tickets;
    private UserRepository users;
    private NotificationController notifications;
    private Ticket ticket;
    private Student student;
    private Staff staff;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);
        NotificationGateway gateway = (token, title, body) -> pushedTo.add(token);
        notifications = new NotificationController(tickets, users, gateway);

        student = new Student("Ayesha Khan", "ayesha@example.edu", "hash", "242001", "BSSE", 5);
        student.setFcmToken("student-device");
        staff = new Staff("Bilal Ahmed", "bilal@example.edu", "hash", "E-31", "Plumbing");
        staff.setFcmToken("staff-device");
        ticket = new Ticket(student, "Leaking tap", "Water drips",
                new Location("Block A", "2", "204"), Category.PLUMBING);
        ReflectionTestUtils.setField(ticket, "ticketId", TICKET_ID);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(ticket));
    }

    private static TicketEvent event(TicketStatus from, TicketStatus to) {
        return new TicketEvent(TICKET_ID, from, to, LocalDateTime.now());
    }

    @Test
    public void notifyStatusChange_assigned_notifiesStaffAndStudent() {
        ticket.assignTo(staff);

        int notified = notifications.notifyStatusChange(
                event(TicketStatus.UNDER_REVIEW, TicketStatus.ASSIGNED));

        assertEquals(2, notified);
        assertEquals(List.of("staff-device", "student-device"), pushedTo);
    }

    @Test
    public void notifyStatusChange_rejected_notifiesOnlyStudent() {
        notifications.notifyStatusChange(event(TicketStatus.UNDER_REVIEW, TicketStatus.REJECTED));

        assertEquals(List.of("student-device"), pushedTo);
    }

    @Test
    public void notifyStatusChange_reopened_notifiesAssignee() {
        ticket.assignTo(staff);

        notifications.notifyStatusChange(event(TicketStatus.RESOLVED, TicketStatus.REOPENED));

        assertEquals(List.of("staff-device"), pushedTo);
    }

    @Test
    public void notifyStatusChange_underReview_notifiesActiveAdminsOnly() {
        Admin active = new Admin("Admin One", "a1@example.edu", "hash", 1);
        active.setFcmToken("admin-device");
        Admin inactive = new Admin("Admin Two", "a2@example.edu", "hash", 1);
        inactive.deactivate();
        when(users.findAll()).thenReturn(List.of(active, inactive, student));

        notifications.notifyStatusChange(event(TicketStatus.REPORTED, TicketStatus.UNDER_REVIEW));

        assertEquals(List.of("admin-device"), pushedTo);
    }

    @Test
    public void notifyStatusChange_unsavedTicket_notifiesNobody() {
        int notified = notifications.notifyStatusChange(
                new TicketEvent(null, TicketStatus.REPORTED, TicketStatus.ASSIGNED,
                        LocalDateTime.now()));

        assertEquals(0, notified);
        assertEquals(List.of(), pushedTo);
    }
}
