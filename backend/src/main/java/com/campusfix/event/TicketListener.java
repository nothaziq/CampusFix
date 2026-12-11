package com.campusfix.event;

/**
 * Observer in the Observer pattern: anything that wants to react to a ticket's status change.
 * Notifications, logging and analytics implement this interface; the ticket does not know
 * who is listening.
 */
public interface TicketListener {

    /**
     * Called once for every status change.
     *
     * @param event what changed
     */
    void onStatusChanged(TicketEvent event);
}
