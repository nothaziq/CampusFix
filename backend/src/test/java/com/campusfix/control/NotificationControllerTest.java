package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.entity.Admin;
import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Notification;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;

import com.campusfix.event.TicketEvent;

import com.campusfix.exception.ValidationException;

import com.campusfix.gateway.NotificationGateway;

import com.campusfix.repository.NotificationRepository;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;

import java.time.LocalDateTime;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

public class NotificationControllerTest {

    private static final long TICKET_ID = 12L;

    private final List<String> pushedTo = new ArrayList<>();
    private TicketRepository tickets;
    private UserRepository users;
    private NotificationRepository stored;
    private NotificationController notifications;
    private Ticket ticket;
    private Student student;
    private Staff staff;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);
        NotificationGateway gateway = (token, title, body) -> pushedTo.add(token);
        stored = mock(NotificationRepository.class);
        when(stored.save(any(Notification.class))).thenAnswer(call -> call.getArgument(0));
        notifications = new NotificationController(tickets, users, gateway, stored);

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

    @Test
    public void notifyStatusChange_noDeviceToken_stillStoresTheNotification() {
        student.setFcmToken(null);

        notifications.notifyStatusChange(event(TicketStatus.UNDER_REVIEW, TicketStatus.REJECTED));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(stored).save(saved.capture());
        assertEquals(student, saved.getValue().getRecipient());
        assertEquals(Long.valueOf(TICKET_ID), saved.getValue().getTicketId());
        assertEquals("CF-12 rejected", saved.getValue().getTitle());
    }

    @Test
    public void getUserNotifications_storedNotifications_mapsThemNewestFirst() {
        Notification newer = new Notification(student, TICKET_ID, "CF-12 resolved", "Leaking tap");
        Notification older = new Notification(student, TICKET_ID, "CF-12 assigned", "Leaking tap");
        when(stored.findByRecipientUserIdOrderBySentAtDesc(7L)).thenReturn(List.of(newer, older));

        List<String> titles = notifications.getUserNotifications(7L).stream()
                .map(view -> view.title()).toList();

        assertEquals(List.of("CF-12 resolved", "CF-12 assigned"), titles);
    }

    @Test
    public void registerDeviceToken_newToken_replacesTheOldOne() {
        when(users.findById(7L)).thenReturn(Optional.of(student));

        notifications.registerDeviceToken(7L, " new-device ");

        assertEquals("new-device", student.getFcmToken());
        verify(users).save(student);
    }

    @Test
    public void registerDeviceToken_tokenAlreadyOnAnotherAccount_movesToTheNewOne() {
        ReflectionTestUtils.setField(student, "userId", 7L);
        ReflectionTestUtils.setField(staff, "userId", 8L);
        staff.setFcmToken("shared-phone");
        when(users.findById(7L)).thenReturn(Optional.of(student));
        when(users.findByFcmToken("shared-phone")).thenReturn(List.of(staff));

        notifications.registerDeviceToken(7L, "shared-phone");

        assertEquals("shared-phone", student.getFcmToken());
        assertNull(staff.getFcmToken());
        verify(users).save(staff);
    }

    @Test
    public void clearDeviceToken_forgetsTheTokenOfThatUser() {
        ReflectionTestUtils.setField(student, "userId", 7L);
        when(users.findById(7L)).thenReturn(Optional.of(student));

        notifications.clearDeviceToken(7L);

        assertNull(student.getFcmToken());
        verify(users).save(student);
    }

    @Test
    public void registerDeviceToken_blankToken_isRefused() {
        assertThrows(ValidationException.class, () -> notifications.registerDeviceToken(7L, " "));
    }
}
