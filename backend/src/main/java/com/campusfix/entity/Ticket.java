package com.campusfix.entity;

import com.campusfix.event.TicketEvent;
import com.campusfix.exception.InvalidStatusTransitionException;
import com.campusfix.exception.ReopenWindowException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Transient;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The central issue record. Its status follows the ticket life cycle. */
@Entity
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long ticketId;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status = TicketStatus.REPORTED;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    @Enumerated(EnumType.STRING)
    private Category category;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime resolvedAt;

    private Integer rating;

    @Column(length = 1000)
    private String resolutionNote;

    @Column(length = 1000)
    private String rejectionReason;

    @Embedded
    private Location location;

    @ManyToOne(optional = false)
    @JoinColumn(name = "reporter_id")
    private Student reporter;

    @ManyToOne
    @JoinColumn(name = "assignee_id")
    private Staff assignee;

    @ManyToOne
    @JoinColumn(name = "department_id")
    private Department department;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "ai_analysis_id")
    private AIAnalysis aiAnalysis;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "ticket_id")
    private List<Comment> comments = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "ticket_id")
    private List<Attachment> attachments = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "ticket_status_history",
            joinColumns = @JoinColumn(name = "ticket_id"))
    @OrderColumn(name = "position")
    private List<StatusChange> history = new ArrayList<>();

    /** Status changes not yet sent to listeners. Kept in memory only, never stored. */
    @Transient
    private final List<TicketEvent> pendingEvents = new ArrayList<>();

    /** Lowest rating a student can give. */
    public static final int MIN_RATING = 1;

    /** Highest rating a student can give. */
    public static final int MAX_RATING = 5;
    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED =
            new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED.put(TicketStatus.REPORTED,
                EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.UNDER_REVIEW));
        ALLOWED.put(TicketStatus.UNDER_REVIEW,
                EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.REJECTED));
        ALLOWED.put(TicketStatus.ASSIGNED, EnumSet.of(TicketStatus.IN_PROGRESS));
        ALLOWED.put(TicketStatus.IN_PROGRESS, EnumSet.of(TicketStatus.RESOLVED));
        ALLOWED.put(TicketStatus.RESOLVED,
                EnumSet.of(TicketStatus.CLOSED, TicketStatus.REOPENED));
        ALLOWED.put(TicketStatus.REOPENED, EnumSet.of(TicketStatus.IN_PROGRESS));
        ALLOWED.put(TicketStatus.CLOSED, EnumSet.noneOf(TicketStatus.class));
        ALLOWED.put(TicketStatus.REJECTED, EnumSet.noneOf(TicketStatus.class));
    }

    /** Needed by JPA. Not for application code. */
    protected Ticket() {

    }

    /** Creates a ticket in status REPORTED. The category is the student's hint. */
    public Ticket(Student reporter, String title, String description,
                  Location location, Category categoryHint) {
        this.reporter = reporter;
        this.title = title;
        this.description = description;
        this.location = location;
        this.category = categoryHint;
        this.history.add(new StatusChange(this.status, LocalDateTime.now()));
    }

    /**
     * Moves the ticket to a new status if the life-cycle rules allow it.
     *
     * @param newStatus the status to move to
     * @throws InvalidStatusTransitionException if the move is not allowed, including any
     *         change to a CLOSED or REJECTED ticket
     * @throws ReopenWindowException if a ticket that is not RESOLVED is reopened
     * @throws IllegalArgumentException if newStatus is null, or if the ticket is moved to
     *         RESOLVED without a resolution note
     */
    public synchronized void changeStatus(TicketStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("newStatus must not be null");
        }
        if (newStatus == TicketStatus.REOPENED && status != TicketStatus.RESOLVED) {
            throw new ReopenWindowException(
                    "Only a RESOLVED ticket can be reopened, but this one is " + status);
        }
        if (!ALLOWED.get(status).contains(newStatus)) {
            if (ALLOWED.get(status).isEmpty()) {
                throw new InvalidStatusTransitionException(
                        "Ticket is already " + status + " and cannot be changed");
            }
            throw new InvalidStatusTransitionException(
                    "Ticket cannot move from " + status + " to " + newStatus);
        }
        if (newStatus == TicketStatus.RESOLVED
                && (resolutionNote == null || resolutionNote.isBlank())) {
            throw new IllegalArgumentException(
                    "A resolution note is required to resolve a ticket");
        }
        TicketStatus oldStatus = this.status;
        this.status = newStatus;
        checkPostconditions(newStatus);
        LocalDateTime now = LocalDateTime.now();
        history.add(new StatusChange(newStatus, now));
        pendingEvents.add(new TicketEvent(ticketId, oldStatus, newStatus, now));
    }

    /**
     * Hands over the status changes made since the last call and forgets them, so each
     * event is published exactly once.
     *
     * @return the pending events, oldest first; empty if nothing changed
     */
    public synchronized List<TicketEvent> drainEvents() {
        List<TicketEvent> drained = List.copyOf(pendingEvents);
        pendingEvents.clear();
        return drained;
    }

    /**
     * Verifies what must hold after a status change.
     * Postcondition: the status equals the requested one.
     * Invariant: a RESOLVED ticket always has a non-blank resolution note.
     */
    private void checkPostconditions(TicketStatus requested) {
        if (status != requested) {
            throw new IllegalStateException("Status was not updated to " + requested);
        }
        if (status == TicketStatus.RESOLVED
                && (resolutionNote == null || resolutionNote.isBlank())) {
            throw new IllegalStateException("A RESOLVED ticket must have a resolution note");
        }
    }

    /**
     * Resolves the ticket with a note describing the fix.
     *
     * @param note what was done; must not be blank
     * @throws IllegalArgumentException if the note is null or blank
     */
    public synchronized void resolve(String note) {
        if (note == null || note.isBlank()) {
            throw new IllegalArgumentException(
                    "A resolution note is required to resolve a ticket");
        }
        String previous = this.resolutionNote;
        this.resolutionNote = note.trim();
        try {
            changeStatus(TicketStatus.RESOLVED);
        } catch (RuntimeException ex) {
            this.resolutionNote = previous;
            throw ex;
        }
        this.resolvedAt = LocalDateTime.now();
    }

    /**
     * Rejects the ticket with a reason.
     *
     * @param reason why the ticket is rejected; must not be blank
     * @throws IllegalArgumentException if the reason is null or blank
     * @throws InvalidStatusTransitionException if the ticket is not UNDER_REVIEW
     */
    public synchronized void reject(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A rejection reason is required");
        }
        changeStatus(TicketStatus.REJECTED);
        this.rejectionReason = reason.trim();
    }

    /**
     * Closes a resolved ticket after the student confirms the fix, and stores the rating.
     * The rating is stored only if the status change is allowed.
     *
     * @param rating from MIN_RATING to MAX_RATING
     * @throws IllegalArgumentException if the rating is out of range
     * @throws InvalidStatusTransitionException if the ticket is not RESOLVED
     */
    public synchronized void confirm(int rating) {
        if (rating < MIN_RATING || rating > MAX_RATING) {
            throw new IllegalArgumentException(
                    "Rating must be from " + MIN_RATING + " to " + MAX_RATING);
        }
        changeStatus(TicketStatus.CLOSED);
        this.rating = rating;
    }

    /**
     * Sets the staff member responsible for this ticket. This does not change the status;
     * call {@link #changeStatus(TicketStatus)} with ASSIGNED for that.
     *
     * @param staff the staff member who will work on the ticket
     */
    public void assignTo(Staff staff) {
        this.assignee = staff;
    }

    /**
     * Adds a comment to this ticket.
     *
     * @param comment the comment to add
     */
    public void addComment(Comment comment) {
        comments.add(comment);
    }

    /**
     * Adds a photo to this ticket.
     *
     * @param attachment the attachment to add
     */
    public void addAttachment(Attachment attachment) {
        attachments.add(attachment);
    }

    /** @return the database id, or null until the ticket has been saved */
    public Long getTicketId() { return ticketId; }

    /** @return the short title the student gave */
    public String getTitle() { return title; }

    /** @return the student's description of the problem */
    public String getDescription() { return description; }

    /** @return the current life-cycle status */
    public synchronized TicketStatus getStatus() { return status; }

    /** @return the priority, or null until the AI or staff sets it */
    public Priority getPriority() { return priority; }

    /** @param priority the new priority */
    public void setPriority(Priority priority) { this.priority = priority; }

    /** @return the category: the student's hint at first, later the AI's or staff's choice */
    public Category getCategory() { return category; }

    /** @param category the new category */
    public void setCategory(Category category) { this.category = category; }

    /** @return when the ticket was reported */
    public LocalDateTime getCreatedAt() { return createdAt; }

    /** @return when the ticket was resolved, or null if it has not been */
    public LocalDateTime getResolvedAt() { return resolvedAt; }

    /** @return the student's rating from MIN_RATING to MAX_RATING, or null if not rated */
    public Integer getRating() { return rating; }

    /** @return the note describing the fix, or null if the ticket is not resolved */
    public String getResolutionNote() { return resolutionNote; }

    /** @return why the ticket was rejected, or null if it was not rejected */
    public String getRejectionReason() { return rejectionReason; }

    /** @return where the problem is */
    public Location getLocation() { return location; }

    /** @return the student who reported the ticket */
    public Student getReporter() { return reporter; }

    /** @return the staff member working on the ticket, or null if unassigned */
    public Staff getAssignee() { return assignee; }

    /** @return the department the ticket is routed to, or null if it has none */
    public Department getDepartment() { return department; }

    /** @param department the department that should handle the ticket, or null for none */
    public void setDepartment(Department department) { this.department = department; }

    /** @return the AI's analysis, or null if there is none yet */
    public AIAnalysis getAiAnalysis() { return aiAnalysis; }

    /** @param aiAnalysis the AI's analysis to store on the ticket */
    public void setAiAnalysis(AIAnalysis aiAnalysis) { this.aiAnalysis = aiAnalysis; }

    /** @return the comments, oldest first, as a read-only list */
    public List<Comment> getComments() { return Collections.unmodifiableList(comments); }

    /** @return the attached photos as a read-only list */
    public List<Attachment> getAttachments() { return Collections.unmodifiableList(attachments); }

    /** @return every status the ticket has had, oldest first, as a read-only list */
    public List<StatusChange> getHistory() { return Collections.unmodifiableList(history); }
}