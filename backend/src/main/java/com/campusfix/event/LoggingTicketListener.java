package com.campusfix.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Concrete observer that writes every status change to the log. */
@Component
public class LoggingTicketListener implements TicketListener {

    private static final Logger log = LoggerFactory.getLogger(LoggingTicketListener.class);

    @Override
    public void onStatusChanged(TicketEvent event) {
        log.info("Ticket {} moved from {} to {}", event.ticketId(), event.oldStatus(),
                event.newStatus());
    }
}
