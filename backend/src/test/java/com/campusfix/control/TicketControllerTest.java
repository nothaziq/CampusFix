package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.Category;
import com.campusfix.entity.Role;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.factory.NewUserData;
import com.campusfix.entity.User;
import com.campusfix.factory.UserFactory;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.util.Optional;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

public class TicketControllerTest {

    private static final long STUDENT_ID = 7L;

    private TicketRepository tickets;
    private UserRepository users;
    private TicketController controller;
    private Student student;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);
        controller = new TicketController(tickets, users);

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
}