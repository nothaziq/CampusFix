package com.campusfix.entity;

/** Life-cycle states of a ticket. */
public enum TicketStatus {
    REPORTED,
    UNDER_REVIEW,
    ASSIGNED,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    REOPENED,
    REJECTED
}