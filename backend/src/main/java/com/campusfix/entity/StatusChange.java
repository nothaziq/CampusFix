package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.time.LocalDateTime;

/** One step in a ticket's life: the status it entered and when. */
@Embeddable
public class StatusChange {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    @Column(nullable = false)
    private LocalDateTime changedAt;

    /** Needed by JPA. Not for application code. */
    protected StatusChange() {
    }

    /**
     * Records that a ticket entered a status.
     *
     * @param status the status the ticket entered
     * @param changedAt when it happened
     */
    public StatusChange(TicketStatus status, LocalDateTime changedAt) {
        this.status = status;
        this.changedAt = changedAt;
    }

    /** @return the status the ticket entered */
    public TicketStatus getStatus() { return status; }

    /** @return when the ticket entered that status */
    public LocalDateTime getChangedAt() { return changedAt; }
}