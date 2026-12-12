package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Category;
import com.campusfix.entity.Priority;
import com.campusfix.entity.Role;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.InvalidStatusTransitionException;
import com.campusfix.exception.ReopenWindowException;
import com.campusfix.exception.ValidationException;
import com.campusfix.factory.NewUserData;
import com.campusfix.factory.UserFactory;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.util.Optional;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

public class TicketControllerTest {

    private static final long STUDENT_ID = 7L;

    private TicketRepository tickets;
    private UserRepository users;
    private TicketEventPublisher events;
    private TicketController controller;
    private Student student;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);

        events = mock(TicketEventPublisher.class);
        controller = new TicketController(tickets, users, events);

        NewUserData data = new NewUserData("Ayesha Khan", "ayesha@example.edu",
                "hash", "242001", "BSSE", 5, null, null, 0);
        student = (Student) UserFactory.create(Role.STUDENT, data);
        ReflectionTestUtils.setField(student, "userId", STUDENT_ID);
        when(users.findById(STUDENT_ID)).thenReturn(Optional.of(student));
    }

    @Test
    public void submitTicket_validRequest_savesTicketWithStatusReported() {
        when(tickets.save(any(Ticket.class))).thenAnswer(call -> {
            Ticket saved = call.getArgument(0);
            ReflectionTestUtils.setField(saved, "ticketId", 1024L);
            return saved;
        });
        SubmitTicketRequest request = new SubmitTicketRequest("Leaking tap in Block A",
                "Water drips all day", "Block A", "2", "204", Category.PLUMBING);

        TicketCreated result = controller.submitTicket(STUDENT_ID, request);

        ArgumentCaptor<Ticket> saved = ArgumentCaptor.forClass(Ticket.class);
        verify(tickets).save(saved.capture());
        assertEquals(TicketStatus.REPORTED, saved.getValue().getStatus());
        assertSame(student, saved.getValue().getReporter());
        assertEquals("Leaking tap in Block A", saved.getValue().getTitle());
        assertEquals(1024L, result.id().longValue());
        assertEquals("CF-1024", result.displayId());
        assertEquals("REPORTED", result.status());
    }

    @Test
    public void submitTicket_blankTitle_isRejectedWithTitleError() {
        SubmitTicketRequest request = new SubmitTicketRequest("   ",
                "Water drips all day", "Block A", "2", "204", Category.PLUMBING);

        ValidationException error = assertThrows(ValidationException.class,
                () -> controller.submitTicket(STUDENT_ID, request));

        assertEquals("title", error.getField());
        verify(tickets, never()).save(any(Ticket.class));
    }

    @Test
    public void submitTicket_blankDescription_isRejectedWithDescriptionError() {
        SubmitTicketRequest request = new SubmitTicketRequest("Leaking tap",
                "", "Block A", "2", "204", Category.PLUMBING);

        ValidationException error = assertThrows(ValidationException.class,
                () -> controller.submitTicket(STUDENT_ID, request));

        assertEquals("description", error.getField());
        verify(tickets, never()).save(any(Ticket.class));
    }

    @Test
    public void submitTicket_missingBuilding_isRejectedWithBuildingError() {
        SubmitTicketRequest request = new SubmitTicketRequest("Leaking tap",
                "Water drips all day", null, "2", "204", Category.PLUMBING);

        ValidationException error = assertThrows(ValidationException.class,
                () -> controller.submitTicket(STUDENT_ID, request));

        assertEquals("building", error.getField());
        verify(tickets, never()).save(any(Ticket.class));
    }

    @Test
    public void submitTicket_missingCategory_isRejectedWithCategoryError() {
        SubmitTicketRequest request = new SubmitTicketRequest("Leaking tap",
                "Water drips all day", "Block A", "2", "204", null);

        ValidationException error = assertThrows(ValidationException.class,
                () -> controller.submitTicket(STUDENT_ID, request));

        assertEquals("category", error.getField());
        verify(tickets, never()).save(any(Ticket.class));
    }

    private Ticket ticketOf(long id, Student reporter) {
        Ticket ticket = new Ticket(reporter, "Ticket " + id, "Details",
                new com.campusfix.entity.Location("Block A", "2", "204"), Category.PLUMBING);
        ReflectionTestUtils.setField(ticket, "ticketId", id);
        return ticket;
    }

    private User userWithRole(Role role, long id, String email) {
        NewUserData data = new NewUserData("Test User", email, "hash",
                "242009", "BSSE", 5, "E-100", "Plumbing", 1);
        User user = UserFactory.create(role, data);
        ReflectionTestUtils.setField(user, "userId", id);
        when(users.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    @Test
    public void listTickets_student_returnsOnlyOwnTickets() {
        when(tickets.findByReporterUserId(STUDENT_ID))
                .thenReturn(List.of(ticketOf(1, student), ticketOf(2, student)));

        List<TicketSummary> result = controller.listTickets(STUDENT_ID, null);

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).id().longValue());
        verify(tickets, never()).findAll();
    }

    @Test
    public void listTickets_staff_returnsOnlyAssignedTickets() {
        userWithRole(Role.STAFF, 20L, "staff@example.edu");
        when(tickets.findByAssigneeUserId(20L)).thenReturn(List.of(ticketOf(3, student)));

        List<TicketSummary> result = controller.listTickets(20L, null);

        assertEquals(1, result.size());
        assertEquals(3L, result.get(0).id().longValue());
        verify(tickets, never()).findAll();
    }

    @Test
    public void listTickets_admin_returnsAllTickets() {
        userWithRole(Role.ADMIN, 30L, "admin@example.edu");
        when(tickets.findAll()).thenReturn(List.of(ticketOf(4, student), ticketOf(5, student)));

        List<TicketSummary> result = controller.listTickets(30L, null);

        assertEquals(2, result.size());
    }

    @Test
    public void listTickets_withStatusFilter_keepsOnlyMatchingTickets() {
        Ticket assigned = ticketOf(6, student);
        assigned.changeStatus(TicketStatus.ASSIGNED);
        Ticket reported = ticketOf(7, student);
        when(tickets.findByReporterUserId(STUDENT_ID)).thenReturn(List.of(assigned, reported));

        List<TicketSummary> result = controller.listTickets(STUDENT_ID, TicketStatus.ASSIGNED);

        assertEquals(1, result.size());
        assertEquals(6L, result.get(0).id().longValue());
        assertEquals("ASSIGNED", result.get(0).status());
    }

    @Test
    public void getTicket_anotherStudent_throwsAccessDenied() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketOf(10, student)));
        userWithRole(Role.STUDENT, 8L, "other@example.edu");

        assertThrows(AccessDeniedException.class, () -> controller.getTicket(8L, 10L));
    }

    @Test
    public void getTicket_reporter_returnsTheTicketDetail() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketOf(10, student)));

        TicketDetail detail = controller.getTicket(STUDENT_ID, 10L);

        assertEquals(10L, detail.id().longValue());
        assertEquals("CF-10", detail.displayId());
        assertEquals(1, detail.timeline().size());
        assertEquals("REPORTED", detail.timeline().get(0).status());
    }

    @Test
    public void getTicket_withAnalysis_returnsTheAiSuggestion() {
        Ticket ticket = ticketOf(10, student);
        ticket.setAiAnalysis(new AIAnalysis(Category.PLUMBING, Priority.HIGH, 0.86,
                "Leaking tap, needs plumber"));
        when(tickets.findById(10L)).thenReturn(Optional.of(ticket));

        TicketDetail detail = controller.getTicket(STUDENT_ID, 10L);

        assertEquals("PLUMBING", detail.aiAnalysis().predictedCategory());
        assertEquals("HIGH", detail.aiAnalysis().predictedPriority());
        assertEquals(0.86, detail.aiAnalysis().confidence(), 0.0001);
        assertEquals("Leaking tap, needs plumber", detail.aiAnalysis().summary());
    }

    @Test
    public void getTicket_withoutAnalysis_aiAnalysisIsNull() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketOf(10, student)));

        assertNull(controller.getTicket(STUDENT_ID, 10L).aiAnalysis());
    }

    private Ticket assignedTicket(long id, User staff) {
        Ticket ticket = ticketOf(id, student);
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.assignTo((Staff) staff);
        when(tickets.findById(id)).thenReturn(Optional.of(ticket));
        return ticket;
    }

    @Test
    public void startTicket_assignedStaff_movesTicketToInProgress() {
        User staff = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        Ticket ticket = assignedTicket(10, staff);

        TicketDetail detail = controller.startTicket(20L, 10L);

        assertEquals("IN_PROGRESS", detail.status());
        assertEquals(TicketStatus.IN_PROGRESS, ticket.getStatus());
        verify(tickets).save(ticket);
    }

    @Test
    public void startTicket_otherStaff_throwsAccessDeniedAndKeepsStatus() {
        User assignee = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        Ticket ticket = assignedTicket(10, assignee);
        userWithRole(Role.STAFF, 21L, "other.staff@example.edu");

        assertThrows(AccessDeniedException.class, () -> controller.startTicket(21L, 10L));

        assertEquals(TicketStatus.ASSIGNED, ticket.getStatus());
    }

    @Test
    public void startTicket_student_throwsAccessDenied() {
        User staff = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        assignedTicket(10, staff);

        assertThrows(AccessDeniedException.class, () -> controller.startTicket(STUDENT_ID, 10L));
    }

    private Ticket inProgressTicket(long id, User staff) {
        Ticket ticket = assignedTicket(id, staff);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        return ticket;
    }

    @Test
    public void resolveTicket_assignedStaffWithNote_movesTicketToResolved() {
        User staff = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        Ticket ticket = inProgressTicket(10, staff);

        TicketDetail detail = controller.resolveTicket(20L, 10L, "Replaced washer");

        assertEquals("RESOLVED", detail.status());
        assertEquals("Replaced washer", detail.resolutionNote());
        verify(tickets).save(ticket);
    }

    @Test
    public void resolveTicket_blankNote_throwsValidationExceptionAndKeepsStatus() {
        User staff = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        Ticket ticket = inProgressTicket(10, staff);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> controller.resolveTicket(20L, 10L, "   "));

        assertEquals("note", ex.getField());
        assertEquals(TicketStatus.IN_PROGRESS, ticket.getStatus());
    }

    @Test
    public void resolveTicket_ticketNotInProgress_throwsInvalidTransition() {
        User staff = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        assignedTicket(10, staff);

        assertThrows(InvalidStatusTransitionException.class,
                () -> controller.resolveTicket(20L, 10L, "Replaced washer"));
    }

    private Ticket resolvedTicket(long id) {
        Ticket ticket = ticketOf(id, student);
        ticket.changeStatus(TicketStatus.ASSIGNED);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        ticket.resolve("Replaced washer");
        when(tickets.findById(id)).thenReturn(Optional.of(ticket));
        return ticket;
    }

    @Test
    public void confirmTicket_reporterWithValidRating_closesTicketAndStoresRating() {
        Ticket ticket = resolvedTicket(10);

        TicketDetail detail = controller.confirmTicket(STUDENT_ID, 10L, 4);

        assertEquals("CLOSED", detail.status());
        assertEquals(Integer.valueOf(4), detail.rating());
        verify(tickets).save(ticket);
    }

    @Test
    public void confirmTicket_ratingZero_throwsValidationExceptionAndKeepsStatus() {
        Ticket ticket = resolvedTicket(10);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> controller.confirmTicket(STUDENT_ID, 10L, 0));

        assertEquals("rating", ex.getField());
        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
    }

    @Test
    public void confirmTicket_ratingSix_throwsValidationExceptionAndKeepsStatus() {
        Ticket ticket = resolvedTicket(10);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> controller.confirmTicket(STUDENT_ID, 10L, 6));

        assertEquals("rating", ex.getField());
        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
    }

    @Test
    public void confirmTicket_otherStudent_throwsAccessDenied() {
        resolvedTicket(10);
        userWithRole(Role.STUDENT, 8L, "other@example.edu");

        assertThrows(AccessDeniedException.class, () -> controller.confirmTicket(8L, 10L, 4));
    }

    @Test
    public void reopenTicket_reporterWithReason_reopensAndKeepsTheReasonAsComment() {
        Ticket ticket = resolvedTicket(10);

        TicketDetail detail = controller.reopenTicket(STUDENT_ID, 10L, "Still leaking");

        assertEquals("REOPENED", detail.status());
        assertEquals(1, ticket.getComments().size());
        assertEquals("Still leaking", ticket.getComments().get(0).getText());
        verify(tickets).save(ticket);
    }

    @Test
    public void reopenTicket_blankReason_throwsValidationExceptionAndKeepsStatus() {
        Ticket ticket = resolvedTicket(10);

        ValidationException ex = assertThrows(ValidationException.class,
                () -> controller.reopenTicket(STUDENT_ID, 10L, "  "));

        assertEquals("reason", ex.getField());
        assertEquals(TicketStatus.RESOLVED, ticket.getStatus());
    }

    @Test
    public void reopenTicket_otherStudent_throwsAccessDenied() {
        resolvedTicket(10);
        userWithRole(Role.STUDENT, 8L, "other@example.edu");

        assertThrows(AccessDeniedException.class,
                () -> controller.reopenTicket(8L, 10L, "Still leaking"));
    }

    @Test
    public void reopenTicket_ticketNotResolved_throwsReopenWindowException() {
        when(tickets.findById(10L)).thenReturn(Optional.of(ticketOf(10, student)));

        assertThrows(ReopenWindowException.class,
                () -> controller.reopenTicket(STUDENT_ID, 10L, "Still leaking"));
    }

    @Test
    public void startTicket_afterSaving_publishesPendingEvents() {
        User staff = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        Ticket ticket = assignedTicket(10, staff);

        controller.startTicket(20L, 10L);

        InOrder order = inOrder(tickets, events);
        order.verify(tickets).save(ticket);
        order.verify(events).publishPending(ticket);
    }

    @Test
    public void resolveTicket_afterSaving_publishesPendingEvents() {
        User staff = userWithRole(Role.STAFF, 20L, "staff@example.edu");
        Ticket ticket = inProgressTicket(10, staff);

        controller.resolveTicket(20L, 10L, "Replaced washer");

        verify(events).publishPending(ticket);
    }

    @Test
    public void confirmTicket_afterSaving_publishesPendingEvents() {
        Ticket ticket = resolvedTicket(10);

        controller.confirmTicket(STUDENT_ID, 10L, 4);

        verify(events).publishPending(ticket);
    }

    @Test
    public void reopenTicket_afterSaving_publishesPendingEvents() {
        Ticket ticket = resolvedTicket(10);

        controller.reopenTicket(STUDENT_ID, 10L, "Still leaking");

        verify(events).publishPending(ticket);
    }
}