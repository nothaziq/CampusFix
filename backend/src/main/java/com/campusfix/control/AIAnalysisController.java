package com.campusfix.control;

import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.gateway.AIServiceGateway;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Asks the AI about a ticket with a time limit and retries, and sends the ticket to
 * manual review when the AI cannot answer.
 */
public class AIAnalysisController {

    /** The lowest confidence that lets a ticket be routed without an admin. */
    public static final double CONFIDENCE_THRESHOLD = 0.70;

    /** How long one AI call may take before it is given up. */
    public static final long TIMEOUT_SECONDS = 8;

    /** How many more tries follow a failed first attempt. */
    public static final int MAX_RETRIES = 2;

    private static final Logger LOG = LoggerFactory.getLogger(AIAnalysisController.class);
    private static final long MILLIS_PER_SECOND = 1000L;

    private final AIServiceGateway gateway;
    private final long timeoutMillis;
    private final int maxRetries;
    private final ExecutorService callExecutor = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "ai-call");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * Creates a controller with the standard limits: 8 seconds and 2 retries.
     *
     * @param gateway the AI service to ask
     */
    public AIAnalysisController(AIServiceGateway gateway) {
        this(gateway, TIMEOUT_SECONDS * MILLIS_PER_SECOND, MAX_RETRIES);
    }

    /**
     * @param gateway the AI service to ask
     * @param timeoutMillis how long one call may take; must be above zero
     * @param maxRetries how many more tries follow a failed first attempt; not negative
     * @throws IllegalArgumentException if a limit is out of range
     */
    public AIAnalysisController(AIServiceGateway gateway, long timeoutMillis, int maxRetries) {
        if (timeoutMillis <= 0) {
            throw new IllegalArgumentException("timeoutMillis must be above zero");
        }
        if (maxRetries < 0) {
            throw new IllegalArgumentException("maxRetries must not be negative");
        }
        this.gateway = gateway;
        this.timeoutMillis = timeoutMillis;
        this.maxRetries = maxRetries;
    }

    /**
     * Asks the AI about the ticket, retrying when a call fails or takes too long.
     *
     * @param ticket the ticket to analyse
     * @return the analysis, or empty when every attempt failed
     */
    public Optional<AIAnalysis> analyzeTicket(Ticket ticket) {
        int attempts = maxRetries + 1;
        for (int attempt = 1; attempt <= attempts; attempt++) {
            Optional<AIAnalysis> result = tryOnce(ticket, attempt, attempts);
            if (result.isPresent()) {
                return result;
            }
            if (Thread.currentThread().isInterrupted()) {
                break;
            }
        }
        LOG.warn("AI could not analyse ticket {}", ticket.getTicketId());
        return Optional.empty();
    }

    /**
     * Sends the ticket to the admin review queue.
     *
     * @param ticket the ticket to move to UNDER_REVIEW
     */
    public void fallbackToManual(Ticket ticket) {
        ticket.changeStatus(TicketStatus.UNDER_REVIEW);
        LOG.info("Ticket {} sent to manual review", ticket.getTicketId());
    }

    /**
     * Analyses a ticket and decides whether it can be routed without an admin.
     *
     * <p>If the AI cannot answer, or is less sure than {@link #CONFIDENCE_THRESHOLD}, the
     * ticket goes to manual review. Otherwise the AI's category and priority are applied.
     *
     * @param ticket the ticket to process
     * @return true if the AI was confident and the ticket is ready to be routed;
     *         false if it was sent to manual review
     */
    public boolean processTicket(Ticket ticket) {
        Optional<AIAnalysis> result = analyzeTicket(ticket);
        if (result.isEmpty()) {
            fallbackToManual(ticket);
            return false;
        }
        AIAnalysis analysis = result.get();
        ticket.setAiAnalysis(analysis);
        if (!analysis.isConfident(CONFIDENCE_THRESHOLD)) {
            LOG.info("AI confidence {} for ticket {} is below {}", analysis.getConfidence(),
                    ticket.getTicketId(), CONFIDENCE_THRESHOLD);
            fallbackToManual(ticket);
            return false;
        }
        ticket.setCategory(analysis.getPredictedCategory());
        ticket.setPriority(analysis.getPredictedPriority());
        return true;
    }

    private Optional<AIAnalysis> tryOnce(Ticket ticket, int attempt, int attempts) {
        Future<AIAnalysis> call = callExecutor.submit(() -> gateway.analyze(
                ticket.getTitle(), ticket.getDescription(), ticket.getCategory()));
        try {
            return Optional.ofNullable(call.get(timeoutMillis, TimeUnit.MILLISECONDS));
        } catch (TimeoutException e) {
            call.cancel(true);
            LOG.warn("AI analysis of ticket {} timed out on attempt {} of {}",
                    ticket.getTicketId(), attempt, attempts);
        } catch (ExecutionException e) {
            LOG.warn("AI analysis of ticket {} failed on attempt {} of {}: {}",
                    ticket.getTicketId(), attempt, attempts, e.getCause().getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            call.cancel(true);
            LOG.warn("AI analysis of ticket {} was interrupted", ticket.getTicketId());
        }
        return Optional.empty();
    }
}