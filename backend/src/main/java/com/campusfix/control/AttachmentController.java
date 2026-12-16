package com.campusfix.control;

import com.campusfix.dto.AttachmentFile;
import com.campusfix.entity.Attachment;
import com.campusfix.entity.AttachmentKind;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.User;
import com.campusfix.exception.InvalidCredentialsException;
import com.campusfix.exception.NotFoundException;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.util.Locale;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Attaches photos to tickets and hands them back to people allowed to see them. */
@Service
public class AttachmentController {

    private static final Logger LOG = LoggerFactory.getLogger(AttachmentController.class);

    private final TicketRepository tickets;
    private final UserRepository users;
    private final UploadValidator validator;

    public AttachmentController(TicketRepository tickets, UserRepository users,
                                UploadValidator validator) {
        this.tickets = tickets;
        this.users = users;
        this.validator = validator;
    }

    /**
     * Checks a photo before the ticket is created, so a bad photo is refused early.
     *
     * @param contentType the file's MIME type
     * @param sizeBytes the file size in bytes
     * @throws com.campusfix.exception.ValidationException if the photo is not acceptable
     */
    public void checkUpload(String contentType, long sizeBytes) {
        validator.validate(contentType, sizeBytes);
    }

    /**
     * Keeps the student's photo in the database and attaches it to the ticket they just
     * reported.
     *
     * @param reporterId the id of the signed-in student, taken from the token
     * @param ticketId the ticket to attach the photo to
     * @param contentType image/jpeg or image/png
     * @param content the photo's bytes
     * @throws com.campusfix.exception.ValidationException if the photo is not acceptable
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller did not report this ticket
     */
    @Transactional
    public void addReportPhoto(Long reporterId, Long ticketId, String contentType,
                               byte[] content) {
        validator.validate(contentType, content.length);
        Ticket ticket = tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
        if (!Objects.equals(ticket.getReporter().getUserId(), reporterId)) {
            throw new AccessDeniedException(
                    "Only the student who reported this ticket can attach a photo");
        }
        attach(ticket, contentType, content, AttachmentKind.REPORT);
        LOG.info("Report photo ({} bytes) attached to ticket {}", content.length, ticketId);
    }

    /**
     * Keeps the photo the assigned staff member took of the finished work and attaches it to
     * the ticket as a resolution photo.
     *
     * @param staffId the id of the signed-in staff member, taken from the token
     * @param ticketId the ticket to attach the photo to
     * @param contentType image/jpeg or image/png
     * @param content the photo's bytes
     * @throws com.campusfix.exception.ValidationException if the photo is not acceptable
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller is not the ticket's assignee
     */
    @Transactional
    public void addResolutionPhoto(Long staffId, Long ticketId, String contentType,
                                   byte[] content) {
        validator.validate(contentType, content.length);
        Ticket ticket = tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
        if (ticket.getAssignee() == null
                || !Objects.equals(ticket.getAssignee().getUserId(), staffId)) {
            throw new AccessDeniedException(
                    "Only the assigned staff member can attach a resolution photo");
        }
        attach(ticket, contentType, content, AttachmentKind.RESOLUTION);
        LOG.info("Resolution photo ({} bytes) attached to ticket {}", content.length, ticketId);
    }

    /**
     * Loads a photo for someone allowed to see its ticket: the reporter, the assigned
     * staff member or an admin.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param attachmentId the photo to load
     * @return the photo's type and bytes
     * @throws InvalidCredentialsException if the token's user no longer exists
     * @throws NotFoundException if there is no such photo
     * @throws AccessDeniedException if the caller may not see the photo's ticket
     */
    @Transactional(readOnly = true)
    public AttachmentFile load(Long userId, Long attachmentId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("Unknown user"));
        Ticket ticket = tickets.findByAttachmentsAttachmentId(attachmentId)
                .orElseThrow(() -> new NotFoundException("Attachment not found"));
        if (!TicketAccess.canView(user, ticket)) {
            throw new AccessDeniedException("You are not allowed to view this photo");
        }
        Attachment attachment = ticket.getAttachments().stream()
                .filter(each -> Objects.equals(each.getAttachmentId(), attachmentId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Attachment not found"));
        return new AttachmentFile(attachment.getFileType(), attachment.getContent());
    }

    private void attach(Ticket ticket, String contentType, byte[] content, AttachmentKind kind) {
        ticket.addAttachment(
                new Attachment(contentType.toLowerCase(Locale.ROOT), kind, content));
        tickets.save(ticket);
    }
}