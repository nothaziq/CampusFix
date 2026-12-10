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

    protected StatusChange() {
    }

    public StatusChange(TicketStatus status, LocalDateTime changedAt) {
        this.status = status;
        this.changedAt = changedAt;
    }

    public TicketStatus getStatus() { return status; }
    public LocalDateTime getChangedAt() { return changedAt; }
}