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

    public Long getNotificationId() { return notificationId; }
    public User getRecipient() { return recipient; }
    public Long getTicketId() { return ticketId; }
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public LocalDateTime getSentAt() { return sentAt; }
}
