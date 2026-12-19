package com.campusfix.control;

import com.campusfix.dto.AIAnalysisView;
import com.campusfix.dto.AttachmentView;
import com.campusfix.dto.CommentAuthor;
import com.campusfix.dto.CommentView;
import com.campusfix.dto.LocationInfo;
import com.campusfix.dto.SubmitTicketRequest;
import com.campusfix.dto.TicketCreated;
import com.campusfix.dto.TicketDetail;
import com.campusfix.dto.TicketSummary;
import com.campusfix.dto.TimelineEntry;
import com.campusfix.dto.UserRef;
import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Comment;
import com.campusfix.entity.Location;
import com.campusfix.entity.Role;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.entity.User;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.exception.InvalidCredentialsException;
import com.campusfix.exception.NotFoundException;
import com.campusfix.exception.ValidationException;
import com.campusfix.repository.TicketRepository;
import com.campusfix.repository.UserRepository;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Creates tickets for students and lists and shows them for every role. */
@Service
public class TicketController {

    private static final Logger LOG = LoggerFactory.getLogger(TicketController.class);
    private static final String DISPLAY_ID_PREFIX = "CF-";
    private static final String NOT_REPORTER_MESSAGE =
            "Only the student who reported this ticket can do that";
    private static final String NOT_ASSIGNEE_MESSAGE =
            "Only the assigned staff member can change this ticket";
    private final TicketRepository tickets;
    private final UserRepository users;
    private final TicketEventPublisher events;

    public TicketController(TicketRepository tickets, UserRepository users,
                            TicketEventPublisher events) {
        this.tickets = tickets;
        this.users = users;
        this.events = events;
    }

    /**
     * Saves a new ticket in status REPORTED. The ticket is stored before anything else
     * happens to it, so a later failure (for example in the AI step) cannot lose it.
     *
     * @param reporterId the id of the signed-in student, taken from the token
     * @param request what the student filled in
     * @return the id, display id and status of the new ticket
     * @throws InvalidCredentialsException if the token's user no longer exists
     * @throws AccessDeniedException if the user is not a student
     * @throws ValidationException if the title, description, building or category is missing
     */
    public TicketCreated submitTicket(Long reporterId, SubmitTicketRequest request) {
        User user = requireUser(reporterId);
        if (!(user instanceof Student reporter)) {
            throw new AccessDeniedException("Only students can report issues");
        }
        validate(request);
        Location location = new Location(request.building(), request.floor(), request.room());
        Ticket ticket = new Ticket(reporter, request.title(), request.description(),
                location, request.category());

        Ticket saved = tickets.save(ticket);
        LOG.info("Ticket {} reported by student {}", saved.getTicketId(), reporterId);
        return new TicketCreated(saved.getTicketId(),
                DISPLAY_ID_PREFIX + saved.getTicketId(), saved.getStatus().name());
    }

    private void validate(SubmitTicketRequest request) {
        requireText("title", request.title(), "Title is required");
        requireText("description", request.description(), "Description is required");
        requireText("building", request.building(), "Building is required");
        if (request.category() == null) {
            throw new ValidationException("category", "Category is required");
        }
        InputRules.requireMaxLength("title", request.title(), InputRules.MAX_SHORT_TEXT);
        InputRules.requireMaxLength("description", request.description(),
                InputRules.MAX_DESCRIPTION);
        InputRules.requireMaxLength("building", request.building(), InputRules.MAX_SHORT_TEXT);
        InputRules.requireMaxLength("floor", request.floor(), InputRules.MAX_SHORT_TEXT);
        InputRules.requireMaxLength("room", request.room(), InputRules.MAX_SHORT_TEXT);
    }

    /**
     * Lists the tickets the caller may see: a student's own, a staff member's assigned
     * ones, or every ticket for an admin.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param statusFilter keep only tickets in this status; null keeps all
     * @return the matching tickets as list rows
     * @throws InvalidCredentialsException if the token's user no longer exists
     */
    public List<TicketSummary> listTickets(Long userId, TicketStatus statusFilter) {
        User user = requireUser(userId);
        List<Ticket> visible = switch (user.getRole()) {
            case STUDENT -> tickets.findByReporterUserId(userId);
            case STAFF -> tickets.findByAssigneeUserId(userId);
            case ADMIN -> tickets.findAll();
        };
        return visible.stream()
                .filter(ticket -> statusFilter == null || ticket.getStatus() == statusFilter)
                .map(TicketController::toSummary)
                .toList();
    }

    /**
     * Shows one ticket to someone who is allowed to see it: the student who reported it,
     * the staff member it is assigned to, or an admin.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param ticketId the ticket to show
     * @return the full ticket detail
     * @throws InvalidCredentialsException if the token's user no longer exists
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller may not see this ticket
     */
    public TicketDetail getTicket(Long userId, Long ticketId) {
        User user = requireUser(userId);
        Ticket ticket = findTicket(ticketId);
        if (!TicketAccess.canView(user, ticket)) {
            throw new AccessDeniedException("You are not allowed to view this ticket");
        }
        return toDetail(ticket, user);
    }

    /**
     * Staff starts work on a ticket assigned to them: ASSIGNED or REOPENED to IN_PROGRESS.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param ticketId the ticket to start
     * @return the updated ticket detail
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller is not the assigned staff member
     * @throws com.campusfix.exception.InvalidStatusTransitionException if the ticket
     *         is not in a status that can be started
     */
    @Transactional
    public TicketDetail startTicket(Long userId, Long ticketId) {
        Ticket ticket = requireAssignedTicket(userId, ticketId);
        ticket.changeStatus(TicketStatus.IN_PROGRESS);
        tickets.save(ticket);
        events.publishPending(ticket);
        LOG.info("Ticket {} started by staff {}", ticketId, userId);
        return toDetail(ticket, requireUser(userId));
    }

    /**
     * Staff resolves a ticket assigned to them: IN_PROGRESS to RESOLVED, with a note
     * describing the fix.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param ticketId the ticket to resolve
     * @param note what was done; must not be blank
     * @return the updated ticket detail
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller is not the assigned staff member
     * @throws ValidationException if the note is missing or blank
     * @throws com.campusfix.exception.InvalidStatusTransitionException if the ticket
     *         is not IN_PROGRESS
     */
    @Transactional
    public TicketDetail resolveTicket(Long userId, Long ticketId, String note) {
        Ticket ticket = requireAssignedTicket(userId, ticketId);
        if (note == null || note.isBlank()) {
            throw new ValidationException("note", "A resolution note is required");
        }
        InputRules.requireMaxLength("note", note, InputRules.MAX_NOTE);
        ticket.resolve(note);
        tickets.save(ticket);
        events.publishPending(ticket);
        LOG.info("Ticket {} resolved by staff {}", ticketId, userId);
        return toDetail(ticket, requireUser(userId));
    }

    /**
     * The student who reported a resolved ticket confirms the fix and rates it:
     * RESOLVED to CLOSED.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param ticketId the ticket to confirm
     * @param rating from 1 to 5
     * @return the updated ticket detail
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller is not the student who reported it
     * @throws ValidationException if the rating is missing or outside 1 to 5
     * @throws com.campusfix.exception.InvalidStatusTransitionException if the ticket
     *         is not RESOLVED
     */
    @Transactional
    public TicketDetail confirmTicket(Long userId, Long ticketId, Integer rating) {
        Ticket ticket = requireReporterTicket(userId, ticketId);
        if (rating == null || rating < Ticket.MIN_RATING || rating > Ticket.MAX_RATING) {
            throw new ValidationException("rating", "Rating must be from "
                    + Ticket.MIN_RATING + " to " + Ticket.MAX_RATING);
        }
        ticket.confirm(rating);
        tickets.save(ticket);
        events.publishPending(ticket);
        LOG.info("Ticket {} confirmed by student {}", ticketId, userId);
        return toDetail(ticket, requireUser(userId));
    }

    /**
     * The student who reported a resolved ticket reopens it because the problem is not
     * fixed: RESOLVED to REOPENED. The reason is kept as a comment on the ticket.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param ticketId the ticket to reopen
     * @param reason why the problem is not fixed; must not be blank
     * @return the updated ticket detail
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller is not the student who reported it
     * @throws ValidationException if the reason is missing or blank
     * @throws com.campusfix.exception.ReopenWindowException if the ticket is not RESOLVED
     */
    @Transactional
    public TicketDetail reopenTicket(Long userId, Long ticketId, String reason) {
        Ticket ticket = requireReporterTicket(userId, ticketId);
        if (reason == null || reason.isBlank()) {
            throw new ValidationException("reason", "Tell us why the problem is not fixed");
        }
        InputRules.requireMaxLength("reason", reason, InputRules.MAX_NOTE);
        ticket.changeStatus(TicketStatus.REOPENED);
        ticket.addComment(new Comment(ticket.getReporter(), reason.trim(), false));
        tickets.save(ticket);
        events.publishPending(ticket);
        LOG.info("Ticket {} reopened by student {}", ticketId, userId);
        return toDetail(ticket, requireUser(userId));
    }
    /**
     * Adds a comment to a ticket. Allowed for the reporter, the assigned staff member
     * and admins: whoever may view the ticket.
     *
     * @param userId the id of the signed-in user, taken from the token
     * @param ticketId the ticket to comment on
     * @param text what the user wrote
     * @return the saved comment
     * @throws NotFoundException if there is no such ticket
     * @throws AccessDeniedException if the caller may not see this ticket
     * @throws ValidationException if the text is missing or blank
     */
    @Transactional
    public CommentView addComment(Long userId, Long ticketId, String text) {
        User user = requireUser(userId);
        Ticket ticket = findTicket(ticketId);
        if (!TicketAccess.canView(user, ticket)) {
            throw new AccessDeniedException("You are not allowed to comment on this ticket");
        }
        if (text == null || text.isBlank()) {
            throw new ValidationException("text", "Comment cannot be empty");
        }
        InputRules.requireMaxLength("text", text, InputRules.MAX_NOTE);
        Comment comment = new Comment(user, text.trim(), false);
        ticket.addComment(comment);
        tickets.save(ticket);
        tickets.flush();
        LOG.info("User {} commented on ticket {}", userId, ticketId);
        return toCommentView(comment);
    }

    /** Finds a ticket and checks that the caller is the student who reported it. */
    private Ticket requireReporterTicket(Long userId, Long ticketId) {
        User user = requireUser(userId);
        Ticket ticket = findTicket(ticketId);
        boolean isReporter = user.getRole() == Role.STUDENT
                && Objects.equals(ticket.getReporter().getUserId(), userId);
        if (!isReporter) {
            throw new AccessDeniedException(NOT_REPORTER_MESSAGE);
        }
        return ticket;
    }

    /** Finds a ticket and checks that the caller is the staff member assigned to it. */
    private Ticket requireAssignedTicket(Long userId, Long ticketId) {
        User user = requireUser(userId);
        Ticket ticket = findTicket(ticketId);
        boolean isAssignee = user.getRole() == Role.STAFF
                && ticket.getAssignee() != null
                && Objects.equals(ticket.getAssignee().getUserId(), userId);
        if (!isAssignee) {
            throw new AccessDeniedException(NOT_ASSIGNEE_MESSAGE);
        }
        return ticket;
    }

    private Ticket findTicket(Long ticketId) {
        return tickets.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket not found"));
    }

    private User requireUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException("Unknown user"));
    }

    private static void requireText(String field, String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field, message);
        }
    }

    private static TicketSummary toSummary(Ticket ticket) {
        return new TicketSummary(
                ticket.getTicketId(),
                displayId(ticket),
                ticket.getTitle(),
                ticket.getStatus().name(),
                nameOf(ticket.getCategory()),
                nameOf(ticket.getPriority()),
                toLocationInfo(ticket.getLocation()),
                toIso(ticket.getCreatedAt()));
    }

    private static TicketDetail toDetail(Ticket ticket, User viewer) {
        return new TicketDetail(
                ticket.getTicketId(),
                displayId(ticket),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus().name(),
                nameOf(ticket.getCategory()),
                nameOf(ticket.getPriority()),
                toLocationInfo(ticket.getLocation()),
                toIso(ticket.getCreatedAt()),
                toIso(ticket.getResolvedAt()),
                ticket.getRating(),
                ticket.getResolutionNote(),
                ticket.getRejectionReason(),
                toUserRef(ticket.getReporter()),
                toUserRef(ticket.getAssignee()),
                toAiView(ticket.getAiAnalysis()),
                toTimeline(ticket),
                toAttachmentViews(ticket),
                toCommentViews(ticket, viewer));
    }

    private static String displayId(Ticket ticket) {
        return DISPLAY_ID_PREFIX + ticket.getTicketId();
    }

    private static List<TimelineEntry> toTimeline(Ticket ticket) {
        return ticket.getHistory().stream()
                .map(change -> new TimelineEntry(change.getStatus().name(),
                        toIso(change.getChangedAt())))
                .toList();
    }

    private static List<AttachmentView> toAttachmentViews(Ticket ticket) {
        return ticket.getAttachments().stream()
                .map(photo -> new AttachmentView(photo.getAttachmentId(),
                        photo.getFileType(), photo.getKind().name()))
                .toList();
    }

    /** The comments the viewer may see, oldest first. Internal notes are hidden from students. */
    private static List<CommentView> toCommentViews(Ticket ticket, User viewer) {
        return ticket.getComments().stream()
                .filter(comment -> comment.isVisibleTo(viewer))
                .map(TicketController::toCommentView)
                .toList();
    }

    private static LocationInfo toLocationInfo(Location where) {
        return where == null ? null
                : new LocationInfo(where.getBuilding(), where.getFloor(), where.getRoom());
    }

    private static UserRef toUserRef(User user) {
        return user == null ? null : new UserRef(user.getUserId(), user.getFullName());
    }

    private static AIAnalysisView toAiView(AIAnalysis analysis) {
        return analysis == null ? null : new AIAnalysisView(
                analysis.getPredictedCategory().name(),
                analysis.getPredictedPriority().name(),
                analysis.getConfidence(),
                analysis.getSummary());
    }

    private static CommentView toCommentView(Comment comment) {
        User author = comment.getAuthor();
        return new CommentView(
                comment.getCommentId(),
                comment.getText(),
                toIso(comment.getPostedAt()),
                new CommentAuthor(author.getUserId(), author.getFullName(),
                        author.getRole().name()));
    }
    private static String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static String toIso(LocalDateTime time) {
        return time == null ? null
                : time.atZone(ZoneId.systemDefault()).toInstant().toString();
    }
}