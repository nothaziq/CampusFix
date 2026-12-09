package com.campusfix.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "ticket_id")
    private List<Comment> comments = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "ticket_id")
    private List<Attachment> attachments = new ArrayList<>();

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
    }

    /** Sets the status. The transition rules are added in the next commits. */
    public void changeStatus(TicketStatus newStatus) {
        this.status = newStatus;
    }

    public void assignTo(Staff staff) {
        this.assignee = staff;
    }

    public void addComment(Comment comment) {
        comments.add(comment);
    }

    public void addAttachment(Attachment attachment) {
        attachments.add(attachment);
    }

    public Long getTicketId() { return ticketId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public TicketStatus getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public Integer getRating() { return rating; }
    public String getResolutionNote() { return resolutionNote; }
    public String getRejectionReason() { return rejectionReason; }
    public Location getLocation() { return location; }
    public Student getReporter() { return reporter; }
    public Staff getAssignee() { return assignee; }
    public Department getDepartment() { return department; }
    public void setDepartment(Department department) { this.department = department; }
    public List<Comment> getComments() { return Collections.unmodifiableList(comments); }
    public List<Attachment> getAttachments() { return Collections.unmodifiableList(attachments); }
}