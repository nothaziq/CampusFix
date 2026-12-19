package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Role;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.ValidationException;
import com.campusfix.factory.NewUserData;
import com.campusfix.factory.UserFactory;
import com.campusfix.repository.DepartmentRepository;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import com.campusfix.security.PasswordHasher;
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** Text longer than its database column must give a validation error, not a 500 (D-19). */
public class InputLengthLimitsTest {

    private static final long STUDENT_ID = 7L;
    private static final long STAFF_ID = 20L;
    private static final long TICKET_ID = 10L;

    private TicketRepository tickets;
    private UserRepository users;
    private TicketController controller;
    private AdminController admin;
    private Ticket ticket;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);
        TicketEventPublisher events = mock(TicketEventPublisher.class);
        controller = new TicketController(tickets, users, events);
        admin = new AdminController(tickets, users, events,
                mock(DepartmentRepository.class), new PasswordHasher());

        Student student = (Student) userWithRole(Role.STUDENT, STUDENT_ID, "ayesha@example.edu");
        Staff staff = (Staff) userWithRole(Role.STAFF, STAFF_ID, "staff@example.edu");
        ticket = new Ticket(student, "Leaking tap", "Water drips all day",
                new Location("Block A", "2", "204"), Category.PLUMBING);
        ticket.assignTo(staff);
        ReflectionTestUtils.setField(ticket, "ticketId", TICKET_ID);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(ticket));
    }

    private User userWithRole(Role role, long id, String email) {
        NewUserData data = new NewUserData("Test User", email, "hash",
                "242009", "BSSE", 5, "E-100", "Plumbing", 1);
        User user = UserFactory.create(role, data);
        ReflectionTestUtils.setField(user, "userId", id);
        when(users.findById(id)).thenReturn(Optional.of(user));
        return user;
    }

    private static String text(int length) {
        return "a".repeat(length);
    }

    private SubmitTicketRequest report(String title, String description, String building,
                                       String floor, String room) {
        return new SubmitTicketRequest(title, description, building, floor, room,
                Category.PLUMBING);
    }

    private void assertFieldRejected(String field, Runnable action) {
        ValidationException ex = assertThrows(ValidationException.class, action::run);
        assertEquals(field, ex.getField());
    }

    @Test
    public void submitTicket_titleOf256Characters_isRejected() {
        assertFieldRejected("title", () -> controller.submitTicket(STUDENT_ID,
                report(text(256), "Water drips", "Block A", "2", "204")));
    }

    @Test
    public void submitTicket_descriptionOf2001Characters_isRejected() {
        assertFieldRejected("description", () -> controller.submitTicket(STUDENT_ID,
                report("Leaking tap", text(2001), "Block A", "2", "204")));
    }

    @Test
    public void submitTicket_buildingOf256Characters_isRejected() {
        assertFieldRejected("building", () -> controller.submitTicket(STUDENT_ID,
                report("Leaking tap", "Water drips", text(256), "2", "204")));
    }

    @Test
    public void submitTicket_floorOf256Characters_isRejected() {
        assertFieldRejected("floor", () -> controller.submitTicket(STUDENT_ID,
                report("Leaking tap", "Water drips", "Block A", text(256), "204")));
    }

    @Test
    public void submitTicket_roomOf256Characters_isRejected() {
        assertFieldRejected("room", () -> controller.submitTicket(STUDENT_ID,
                report("Leaking tap", "Water drips", "Block A", "2", text(256))));
    }

    @Test
    public void submitTicket_textsAtExactlyTheLimits_areAccepted() {
        when(tickets.save(any(Ticket.class))).thenAnswer(call -> {
            Ticket saved = call.getArgument(0);
            ReflectionTestUtils.setField(saved, "ticketId", 1L);
            return saved;
        });

        TicketCreated created = controller.submitTicket(STUDENT_ID,
                report(text(255), text(2000), text(255), text(255), text(255)));

        assertEquals("REPORTED", created.status());
    }

    @Test
    public void addComment_textOf1001Characters_isRejected() {
        assertFieldRejected("text",
                () -> controller.addComment(STUDENT_ID, TICKET_ID, text(1001)));
    }

    @Test
    public void resolveTicket_noteOf1001Characters_isRejected() {
        assertFieldRejected("note",
                () -> controller.resolveTicket(STAFF_ID, TICKET_ID, text(1001)));
    }

    @Test
    public void reopenTicket_reasonOf1001Characters_isRejected() {
        assertFieldRejected("reason",
                () -> controller.reopenTicket(STUDENT_ID, TICKET_ID, text(1001)));
    }

    @Test
    public void rejectTicket_reasonOf1001Characters_isRejected() {
        assertFieldRejected("reason", () -> admin.rejectTicket(TICKET_ID, text(1001)));
    }
}