package com.campusfix.api;

import com.campusfix.control.AttachmentController;
import com.campusfix.control.TicketAnalysisTrigger;
import com.campusfix.control.TicketController;
import com.campusfix.dto.CommentRequest;
import com.campusfix.dto.CommentView;
import com.campusfix.dto.ConfirmRequest;
import com.campusfix.dto.ReopenRequest;
import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.entity.Category;
import com.campusfix.entity.TicketStatus;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Thin REST layer for tickets. The signed-in user always comes from the token.
 * All logic lives in TicketController and AttachmentController.
 */
@RestController
@RequestMapping("/api/tickets")
public class TicketApi {

    private final TicketController tickets;
    private final AttachmentController attachments;
    private final TicketAnalysisTrigger analysis;

    /** Creates the API with no AI analysis, for tests that do not need it. */
    public TicketApi(TicketController tickets, AttachmentController attachments) {
        this(tickets, attachments, ticketId -> { });
    }

    @Autowired
    public TicketApi(TicketController tickets, AttachmentController attachments,
                     TicketAnalysisTrigger analysis) {
        this.tickets = tickets;
        this.attachments = attachments;
        this.analysis = analysis;
    }

    /** Lists the tickets the caller may see, optionally only those in one status. */
    @GetMapping
    public List<TicketSummary> list(@AuthenticationPrincipal Long userId,
                                    @RequestParam(name = "status", required = false)
                                    TicketStatus status) {
        return tickets.listTickets(userId, status);
    }

    /** Shows one ticket to someone who is allowed to see it. */
    @GetMapping("/{id}")
    public TicketDetail get(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return tickets.getTicket(userId, id);
    }

    /**
     * Reports a new issue from a form, with an optional photo in the "image" part,
     * and answers 201. A bad photo is refused before the ticket is saved.
     */
    @PostMapping
    public ResponseEntity<TicketCreated> create(
            @AuthenticationPrincipal Long userId,
            @RequestParam(name = "title", required = false) String title,
            @RequestParam(name = "description", required = false) String description,
            @RequestParam(name = "building", required = false) String building,
            @RequestParam(name = "floor", required = false) String floor,
            @RequestParam(name = "room", required = false) String room,
            @RequestParam(name = "category", required = false) Category category,
            @RequestParam(name = "image", required = false) MultipartFile image) {
        checkPhoto(image);
        SubmitTicketRequest request = new SubmitTicketRequest(
                title, description, building, floor, room, category);
        TicketCreated created = tickets.submitTicket(userId, request);
        attachPhoto(userId, created.id(), image);
        analysis.analyzeLater(created.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /** Staff starts work on a ticket assigned to them. */
    @PostMapping("/{id}/start")
    public TicketDetail start(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return tickets.startTicket(userId, id);
    }

    /**
     * Staff resolves a ticket with a note describing the fix and an optional photo of the
     * finished work. A bad photo is refused before the ticket changes.
     */
    @PostMapping("/{id}/resolve")
    public TicketDetail resolve(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                @RequestParam(name = "note", required = false) String note,
                                @RequestParam(name = "image", required = false)
                                MultipartFile image) {
        checkPhoto(image);
        TicketDetail resolved = tickets.resolveTicket(userId, id, note);
        if (!hasPhoto(image)) {
            return resolved;
        }
        attachments.addResolutionPhoto(userId, id, image.getContentType(), readBytes(image));
        return tickets.getTicket(userId, id);
    }

    /** The reporting student confirms the fix and rates it from 1 to 5. */
    @PostMapping("/{id}/confirm")
    public TicketDetail confirm(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                @RequestBody ConfirmRequest request) {
        return tickets.confirmTicket(userId, id, request.rating());
    }

    /**
     * Adds a comment to a ticket. The reporter, the assignee and admins may comment.
     *
     * @return 201 with the new comment; 400 if the text is blank, 403 if not allowed
     */
    @PostMapping("/{id}/comments")
    public ResponseEntity<CommentView> comment(@AuthenticationPrincipal Long userId,
                                               @PathVariable Long id,
                                               @RequestBody CommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tickets.addComment(userId, id, request.text()));
    }

    /** The reporting student reopens a resolved ticket and says why. */
    @PostMapping("/{id}/reopen")
    public TicketDetail reopen(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                               @RequestBody ReopenRequest request) {
        return tickets.reopenTicket(userId, id, request.reason());
    }

    private static boolean hasPhoto(MultipartFile image) {
        return image != null && !image.isEmpty();
    }

    /** Refuses a bad photo before the ticket is saved; does nothing without a photo. */
    private void checkPhoto(MultipartFile image) {
        if (hasPhoto(image)) {
            attachments.checkUpload(image.getContentType(), image.getSize());
        }
    }

    /** Stores the photo on the ticket that was just saved; does nothing without a photo. */
    private void attachPhoto(Long userId, Long ticketId, MultipartFile image) {
        if (hasPhoto(image)) {
            attachments.addReportPhoto(userId, ticketId, image.getContentType(),
                    readBytes(image));
        }
    }

    private static byte[] readBytes(MultipartFile image) {
        try {
            return image.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded photo", e);
        }
    }
}