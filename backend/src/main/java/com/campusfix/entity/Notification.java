package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.LocalDateTime;

/** One message shown to one user in the app, also sent as a push when FCM is set up. */
@Entity
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long notificationId;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    private Long ticketId;

    @Column(nullable = false)
    private String title;

    @Column(length = 1000)
    private String message;

    @Column(name = "is_read")
    private boolean read;

    private LocalDateTime sentAt = LocalDateTime.now();

    protected Notification() {
    }

    /**
     * @param recipient who the notification is for
     * @param ticketId  the ticket it is about; may be null
     * @param title     the short title
     * @param message   the message text
     */
    public Notification(User recipient, Long ticketId, String title, String message) {
        this.recipient = recipient;
        this.ticketId = ticketId;
        this.title = title;
        this.message = message;
    }

    /** Marks the notification as seen by its recipient. */
    public void markRead() {
        this.read = true;
    }

    /** @return the notification id, or null until it is saved */
    public Long getNotificationId() { return notificationId; }
    /** @return who the notification is for */
    public User getRecipient() { return recipient; }
    /** @return the ticket it is about, or null */
    public Long getTicketId() { return ticketId; }
    /** @return the short title */
    public String getTitle() { return title; }
    /** @return the message text */
    public String getMessage() { return message; }
    /** @return true once the recipient has seen it */
    public boolean isRead() { return read; }
    /** @return when the notification was created */
    public LocalDateTime getSentAt() { return sentAt; }
}
