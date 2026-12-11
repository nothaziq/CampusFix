package com.campusfix.control;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.campusfix.dto.CommentView;
import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Role;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.NotFoundException;
import com.campusfix.exception.ValidationException;
import com.campusfix.factory.NewUserData;
import com.campusfix.factory.UserFactory;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.util.Optional;
import org.junit.Before;
import org.junit.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
public class TicketControllerCommentsTest {
    private static final long STUDENT_ID = 7L;
    private static final long TICKET_ID = 10L;
    private TicketRepository tickets;
    private UserRepository users;
    private TicketController controller;
    private Ticket ticket;
    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);
        controller = new TicketController(tickets, users, mock(TicketEventPublisher.class));
        Student student = (Student) userWithRole(Role.STUDENT, STUDENT_ID, "ayesha@example.edu");
        ticket = new Ticket(student, "Leaking tap", "Water drips all day",
                new Location("Block A", "2", "204"), Category.PLUMBING);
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
    @Test
    public void addComment_reporter_savesCommentAndReturnsIt() {
        CommentView view = controller.addComment(STUDENT_ID, TICKET_ID, "Thanks, it is fixed");
        assertEquals("Thanks, it is fixed", view.text());
        assertEquals(Long.valueOf(STUDENT_ID), view.author().id());
        assertEquals("STUDENT", view.author().role());
        assertEquals(1, ticket.getComments().size());
        verify(tickets).save(ticket);
    }
    @Test
    public void addComment_blankText_throwsValidationException() {
        ValidationException ex = assertThrows(ValidationException.class,
                () -> controller.addComment(STUDENT_ID, TICKET_ID, "   "));
        assertEquals("text", ex.getField());
        assertEquals(0, ticket.getComments().size());
    }
    @Test
    public void addComment_otherStudent_throwsAccessDenied() {
        userWithRole(Role.STUDENT, 8L, "other@example.edu");
        assertThrows(AccessDeniedException.class,
                () -> controller.addComment(8L, TICKET_ID, "Hello"));
    }
    @Test
    public void addComment_unknownTicket_throwsNotFound() {
        assertThrows(NotFoundException.class,
                () -> controller.addComment(STUDENT_ID, 99L, "Hello"));
    }
}