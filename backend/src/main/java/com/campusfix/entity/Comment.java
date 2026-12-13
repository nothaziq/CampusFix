package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

/** Message posted on a ticket. */
@Entity
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long commentId;

    @Column(nullable = false, length = 1000)
    private String text;

    private LocalDateTime postedAt = LocalDateTime.now();

    private boolean internal;

    @ManyToOne(optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    /** Needed by JPA to load a comment from the database; not for application code. */
    protected Comment() {
    }

    /**
     * Creates a comment written by a user.
     *
     * @param author who wrote it
     * @param text what they wrote
     * @param internal true if students must not see it
     */
    public Comment(User author, String text, boolean internal) {
        this.author = author;
        this.text = text;
        this.internal = internal;
    }

    /** Replaces the text of this comment. */
    public void edit(String newText) {
        this.text = newText;
    }

    /**
     * A public comment is visible to everyone. An internal comment is hidden
     * from students and visible to staff and admins.
     */
    public boolean isVisibleTo(User viewer) {
        return !internal || viewer.getRole() != Role.STUDENT;
    }

    /** @return the database id, or null until the comment has been saved */
    public Long getCommentId() { return commentId; }

    /** @return what the author wrote */
    public String getText() { return text; }

    /** @return when the comment was posted */
    public LocalDateTime getPostedAt() { return postedAt; }

    /** @return true if the comment is hidden from students */
    public boolean isInternal() { return internal; }

    /** @return the user who wrote the comment */
    public User getAuthor() { return author; }
}