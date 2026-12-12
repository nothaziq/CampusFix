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

    protected Comment() {
    }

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
        if (!internal) {
            return true;
        }
        return viewer.getRole() != Role.STUDENT;
    }

    public Long getCommentId() { return commentId; }
    public String getText() { return text; }
    public LocalDateTime getPostedAt() { return postedAt; }
    public boolean isInternal() { return internal; }
    public User getAuthor() { return author; }
}