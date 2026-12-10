package com.campusfix.scheduler;

import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Closes RESOLVED tickets that the student has not answered within 72 hours. */
public class AutoCloseScheduler {

    private static final Logger log = LoggerFactory.getLogger(AutoCloseScheduler.class);

    static final Duration AUTO_CLOSE_AFTER = Duration.ofHours(72);

    /**
     * Closes every ticket that has been RESOLVED for at least 72 hours.
     *
     * @param tickets the tickets to check
     * @param now     the current time, passed in so the rule can be tested
     * @return how many tickets were closed
     */
    public int closeExpired(Collection<Ticket> tickets, LocalDateTime now) {
        int closed = 0;
        for (Ticket ticket : tickets) {
            synchronized (ticket) {
                if (isExpired(ticket, now)) {
                    ticket.changeStatus(TicketStatus.CLOSED);
                    closed++;
                }
            }
        }
        log.info("Auto-close checked {} tickets, closed {}", tickets.size(), closed);
        return closed;
    }
        log.info("Auto-close checked {} tickets, closed {}", tickets.size(), closed);
        return closed;
    }

    private boolean isExpired(Ticket ticket, LocalDateTime now) {
        return ticket.getStatus() == TicketStatus.RESOLVED
                && ticket.getResolvedAt() != null
                && !now.isBefore(ticket.getResolvedAt().plus(AUTO_CLOSE_AFTER));
    }
}