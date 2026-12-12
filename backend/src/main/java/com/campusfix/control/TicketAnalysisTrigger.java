package com.campusfix.control;

/** Starts the AI analysis of a saved ticket without making the caller wait. */
@FunctionalInterface
public interface TicketAnalysisTrigger {

    /**
     * Schedules the analysis and returns at once.
     *
     * @param ticketId the id of a ticket that is already saved
     */
    void analyzeLater(Long ticketId);
}