package com.campusfix.control;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.campusfix.dto.AttachmentFile;
import com.campusfix.entity.Attachment;
import com.campusfix.entity.AttachmentKind;
import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Role;
import com.campusfix.entity.Staff;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import com.campusfix.exception.InvalidCredentialsException;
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

public class AttachmentControllerTest {

    private static final long STUDENT_ID = 7L;
    private static final long TICKET_ID = 10L;
    private static final long ATTACHMENT_ID = 5L;
    private static final byte[] BYTES = {1, 2, 3};

    private TicketRepository tickets;
    private UserRepository users;
    private AttachmentStorage storage;
    private AttachmentController controller;
    private Ticket ticket;

    @Before
    public void setUp() {
        tickets = mock(TicketRepository.class);
        users = mock(UserRepository.class);
        storage = mock(AttachmentStorage.class);
        controller = new AttachmentController(tickets, users, storage, new UploadValidator());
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

    private void givenStoredPhoto() {
        Attachment photo = new Attachment("abc.jpg", "image/jpeg", AttachmentKind.REPORT);
        ReflectionTestUtils.setField(photo, "attachmentId", ATTACHMENT_ID);
        ticket.addAttachment(photo);
        when(tickets.findByAttachmentsAttachmentId(ATTACHMENT_ID)).thenReturn(Optional.of(ticket));
        when(storage.read("abc.jpg")).thenReturn(BYTES);
    }

    @Test
    public void addReportPhoto_reporter_storesTheFileAndAddsAnAttachment() {
        when(storage.save("image/jpeg", BYTES)).thenReturn("abc.jpg");

        controller.addReportPhoto(STUDENT_ID, TICKET_ID, "image/jpeg", BYTES);

        assertEquals(1, ticket.getAttachments().size());
        Attachment saved = ticket.getAttachments().get(0);
        assertEquals("abc.jpg", saved.getUrl());
        assertEquals("image/jpeg", saved.getFileType());
        assertEquals(AttachmentKind.REPORT, saved.getKind());
        verify(tickets).save(ticket);
    }

    @Test
    public void addReportPhoto_pdf_throwsValidationAndStoresNothing() {
        assertThrows(ValidationException.class, () ->
                controller.addReportPhoto(STUDENT_ID, TICKET_ID, "application/pdf", BYTES));

        verify(storage, never()).save(anyString(), any(byte[].class));
    }

    @Test
    public void addReportPhoto_otherStudent_throwsAccessDenied() {
        userWithRole(Role.STUDENT, 8L, "other@example.edu");

        assertThrows(AccessDeniedException.class, () ->
                controller.addReportPhoto(8L, TICKET_ID, "image/jpeg", BYTES));

        verify(storage, never()).save(anyString(), any(byte[].class));
    }

    @Test
    public void addReportPhoto_unknownTicket_throwsNotFound() {
        assertThrows(NotFoundException.class, () ->
                controller.addReportPhoto(STUDENT_ID, 99L, "image/jpeg", BYTES));
    }

    @Test
    public void load_reporter_returnsTheTypeAndBytes() {
        givenStoredPhoto();

        AttachmentFile file = controller.load(STUDENT_ID, ATTACHMENT_ID);

        assertEquals("image/jpeg", file.contentType());
        assertArrayEquals(BYTES, file.content());
    }

    @Test
    public void load_admin_isAllowed() {
        givenStoredPhoto();
        userWithRole(Role.ADMIN, 1L, "admin@example.edu");

        assertEquals("image/jpeg", controller.load(1L, ATTACHMENT_ID).contentType());
    }

    @Test
    public void load_otherStudent_throwsAccessDenied() {
        givenStoredPhoto();
        userWithRole(Role.STUDENT, 8L, "other@example.edu");

        assertThrows(AccessDeniedException.class, () -> controller.load(8L, ATTACHMENT_ID));
    }

    @Test
    public void load_unknownAttachment_throwsNotFound() {
        assertThrows(NotFoundException.class, () -> controller.load(STUDENT_ID, 99L));
    }

    @Test
    public void checkUpload_jpeg_isAccepted() {
        controller.checkUpload("image/jpeg", 1000);
    }

    @Test
    public void checkUpload_pdf_throwsValidation() {
        assertThrows(ValidationException.class,
                () -> controller.checkUpload("application/pdf", 1000));
    }

    @Test
    public void load_unknownUser_throwsInvalidCredentials() {
        assertThrows(InvalidCredentialsException.class,
                () -> controller.load(404L, ATTACHMENT_ID));
    }

    @Test
    public void load_ticketWithoutThatAttachment_throwsNotFound() {
        when(tickets.findByAttachmentsAttachmentId(99L)).thenReturn(Optional.of(ticket));

        assertThrows(NotFoundException.class, () -> controller.load(STUDENT_ID, 99L));
    }

    @Test
    public void addResolutionPhoto_assignee_storesAResolutionAttachment() {
        Staff staff = (Staff) userWithRole(Role.STAFF, 31L, "bilal@example.edu");
        ticket.assignTo(staff);
        when(storage.save("image/jpeg", BYTES)).thenReturn("fixed.jpg");

        controller.addResolutionPhoto(31L, TICKET_ID, "image/jpeg", BYTES);

        Attachment saved = ticket.getAttachments().get(0);
        assertEquals("fixed.jpg", saved.getUrl());
        assertEquals(AttachmentKind.RESOLUTION, saved.getKind());
        verify(tickets).save(ticket);
    }

    @Test
    public void addResolutionPhoto_notTheAssignee_throwsAccessDenied() {
        ticket.assignTo((Staff) userWithRole(Role.STAFF, 31L, "bilal@example.edu"));
        userWithRole(Role.STAFF, 32L, "sara@example.edu");

        assertThrows(AccessDeniedException.class, () ->
                controller.addResolutionPhoto(32L, TICKET_ID, "image/jpeg", BYTES));

        verify(storage, never()).save(anyString(), any(byte[].class));
    }
}
