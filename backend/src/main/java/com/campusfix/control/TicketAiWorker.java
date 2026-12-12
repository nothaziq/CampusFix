package com.campusfix.control;

import com.campusfix.entity.Ticket;
import com.campusfix.event.TicketEventPublisher;
import com.campusfix.repository.DepartmentRepository;
import com.campusfix.repository.TicketRepository;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Runs the AI analysis of saved tickets on background threads, so submitting a ticket
 * never waits for the AI (NFR3). Each run loads the ticket, lets the AI decide, routes it
 * when the AI was confident, saves it and tells the listeners about the status change,
 * all in one transaction.
 */
@Service
public class TicketAiWorker implements TicketAnalysisTrigger {

    private static final Logger LOG = LoggerFactory.getLogger(TicketAiWorker.class);
    private static final int WORKER_THREADS = 2;

    private final TicketRepository tickets;
    private final DepartmentRepository departments;
    private final AIAnalysisController analysis;
    private final RoutingController routing;
    private final TicketEventPublisher events;
    private final TransactionTemplate transaction;
    private final ExecutorService workers = Executors.newFixedThreadPool(WORKER_THREADS,
            runnable -> {
                Thread thread = new Thread(runnable, "ai-worker");
                thread.setDaemon(true);
                return thread;
            });

    /**
     * @param tickets where tickets are loaded and saved
     * @param departments where the departments for routing are loaded
     * @param analysis decides what happens to a ticket after the AI has looked at it
     * @param routing picks the department and the staff member for a confident ticket
     * @param events tells listeners about each status change after it is saved
     * @param transactionManager used to run each analysis in its own transaction
     */
    public TicketAiWorker(TicketRepository tickets, DepartmentRepository departments,
                          AIAnalysisController analysis, RoutingController routing,
                          TicketEventPublisher events,
                          PlatformTransactionManager transactionManager) {
        this.tickets = tickets;
        this.departments = departments;
        this.analysis = analysis;
        this.routing = routing;
        this.events = events;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    @Override
    public void analyzeLater(Long ticketId) {
        workers.execute(() -> analyze(ticketId));
    }

    /** Runs one analysis on the calling thread. A failure is logged and never thrown. */
    void analyze(Long ticketId) {
        try {
            transaction.executeWithoutResult(status -> {
                Ticket ticket = tickets.findById(ticketId).orElse(null);
                if (ticket == null) {
                    LOG.warn("Ticket {} not found, nothing to analyse", ticketId);
                    return;
                }
                boolean confident = analysis.processTicket(ticket);
                if (confident && !routing.routeTicket(ticket, departments.findAll())) {
                    analysis.fallbackToManual(ticket);
                }
                tickets.save(ticket);
                events.publishPending(ticket);
            });
        } catch (RuntimeException ex) {
            LOG.error("AI worker failed for ticket {}", ticketId, ex);
        }
    }
}