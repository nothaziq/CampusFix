package com.campusfix.scheduler;

import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.repository.TicketRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs the 72-hour auto-close rule on a timer (FR11). It loads the RESOLVED tickets, lets
 * {@link AutoCloseScheduler} close the expired ones, saves them and tells the listeners,
 * so the assigned staff member is notified like any other status change.
 */
@Component
public class AutoCloseJob {

    private static final Logger log = LoggerFactory.getLogger(AutoCloseJob.class);

    private final TicketRepository tickets;
    private final TicketEventPublisher events;
    private final AutoCloseScheduler scheduler = new AutoCloseScheduler();

    /**
     * @param tickets where RESOLVED tickets are loaded and closed ones saved
     * @param events  announces each closed ticket after it is saved
     */
    public AutoCloseJob(TicketRepository tickets, TicketEventPublisher events) {
        this.tickets = tickets;
        this.events = events;
    }

    /**
     * Runs the auto-close rule now. Spring calls it every hour by default, first one minute
     * after start-up; the times come from {@code campusfix.auto-close.*} properties.
     */
    @Scheduled(initialDelayString = "${campusfix.auto-close.initial-delay-ms:60000}",
            fixedDelayString = "${campusfix.auto-close.interval-ms:3600000}")
    public void run() {
        runAt(LocalDateTime.now());
    }

    /**
     * Closes every RESOLVED ticket whose 72 hours are over at the given time.
     *
     * @param now the current time, passed in so tests can choose it
     * @return how many tickets were closed
     */
    @Transactional
    public int runAt(LocalDateTime now) {
        List<Ticket> resolved = tickets.findByStatus(TicketStatus.RESOLVED);
        int closed = scheduler.closeExpired(resolved, now);
        if (closed > 0) {
            for (Ticket ticket : resolved) {
                if (ticket.getStatus() == TicketStatus.CLOSED) {
                    tickets.save(ticket);
                    events.publishPending(ticket);
                }
            }
            log.info("Auto-close job closed {} tickets", closed);
        }
        return closed;
    }
}
