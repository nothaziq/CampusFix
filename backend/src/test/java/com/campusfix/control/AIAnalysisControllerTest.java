package com.campusfix.control;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Category;
import com.campusfix.entity.Location;
import com.campusfix.entity.Priority;
import com.campusfix.entity.Student;
import com.campusfix.entity.Ticket;
import com.campusfix.entity.TicketStatus;
import com.campusfix.exception.AIServiceException;
import com.campusfix.gateway.AIServiceGateway;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Test;

public class AIAnalysisControllerTest {

    private static final long SHORT_TIMEOUT_MILLIS = 100;
    private static final long SLOW_ANSWER_MILLIS = 1_000;
    private static final int TWO_RETRIES = 2;
    private static final int THREE_ATTEMPTS = 3;

    private Ticket newTicket() {
        Student student = new Student("Ayesha Khan", "ayesha@example.edu", "hash",
                "242001", "BSSE", 5);
        Location location = new Location("Block A", "2", "204");
        return new Ticket(student, "Leaking tap", "Water drips all day",
                location, Category.PLUMBING);
    }

    private AIAnalysis goodAnswer() {
        return new AIAnalysis(Category.PLUMBING, Priority.MEDIUM, 0.9, "Leaking tap");
    }

    private AIAnalysis slowAnswer() {
        try {
            Thread.sleep(SLOW_ANSWER_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return goodAnswer();
    }

    @Test
    public void processTicket_gatewayTimesOut_ticketGoesToUnderReview() {
        AIServiceGateway slow = (title, description, category) -> slowAnswer();
        AIAnalysisController controller =
                new AIAnalysisController(slow, SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        controller.processTicket(ticket);

        assertEquals(TicketStatus.UNDER_REVIEW, ticket.getStatus());
    }

    @Test
    public void processTicket_gatewayKeepsFailing_triesThreeTimesThenUnderReview() {
        AtomicInteger calls = new AtomicInteger();
        AIServiceGateway failing = (title, description, category) -> {
            calls.incrementAndGet();
            throw new AIServiceException("AI is down");
        };
        AIAnalysisController controller =
                new AIAnalysisController(failing, SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        controller.processTicket(ticket);

        assertEquals(THREE_ATTEMPTS, calls.get());
        assertEquals(TicketStatus.UNDER_REVIEW, ticket.getStatus());
    }

    @Test
    public void analyzeTicket_firstAttemptFailsSecondWorks_returnsTheAnalysis() {
        AtomicInteger calls = new AtomicInteger();
        AIServiceGateway flaky = (title, description, category) -> {
            if (calls.incrementAndGet() == 1) {
                throw new AIServiceException("one-off glitch");
            }
            return goodAnswer();
        };
        AIAnalysisController controller =
                new AIAnalysisController(flaky, SHORT_TIMEOUT_MILLIS, TWO_RETRIES);

        Optional<AIAnalysis> result = controller.analyzeTicket(newTicket());

        assertTrue(result.isPresent());
        assertEquals(2, calls.get());
    }

    private AIServiceGateway answeringWithConfidence(double confidence) {
        return (title, description, category) ->
                new AIAnalysis(Category.ELECTRICAL, Priority.HIGH, confidence, "Broken light");
    }

    @Test
    public void processTicket_confidenceJustBelowThreshold_underReviewAndReturnsFalse() {
        AIAnalysisController controller = new AIAnalysisController(
                answeringWithConfidence(0.69), SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        assertFalse(controller.processTicket(ticket));
        assertEquals(TicketStatus.UNDER_REVIEW, ticket.getStatus());
    }

    @Test
    public void processTicket_confidenceExactlyAtThreshold_staysReportedAndReturnsTrue() {
        AIAnalysisController controller = new AIAnalysisController(
                answeringWithConfidence(0.70), SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        assertTrue(controller.processTicket(ticket));
        assertEquals(TicketStatus.REPORTED, ticket.getStatus());
    }

    @Test
    public void processTicket_confidenceJustAboveThreshold_returnsTrue() {
        AIAnalysisController controller = new AIAnalysisController(
                answeringWithConfidence(0.71), SHORT_TIMEOUT_MILLIS, TWO_RETRIES);

        assertTrue(controller.processTicket(newTicket()));
    }

    @Test
    public void processTicket_confident_appliesPredictedCategoryAndPriority() {
        AIAnalysisController controller = new AIAnalysisController(
                answeringWithConfidence(0.90), SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        controller.processTicket(ticket);

        assertEquals(Category.ELECTRICAL, ticket.getCategory());
        assertEquals(Priority.HIGH, ticket.getPriority());
    }

    @Test
    public void processTicket_lowConfidence_keepsTheStudentsCategoryAndSetsNoPriority() {
        AIAnalysisController controller = new AIAnalysisController(
                answeringWithConfidence(0.30), SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        controller.processTicket(ticket);

        assertEquals(Category.PLUMBING, ticket.getCategory());
        assertNull(ticket.getPriority());
    }

    @Test
    public void processTicket_confident_analysisIsStoredOnTheTicket() {
        AIAnalysisController controller = new AIAnalysisController(
                answeringWithConfidence(0.90), SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        controller.processTicket(ticket);

        assertNotNull(ticket.getAiAnalysis());
        assertEquals(0.90, ticket.getAiAnalysis().getConfidence(), 0.0001);
    }

    @Test
    public void processTicket_notConfident_analysisIsStillStoredForTheAdmin() {
        AIAnalysisController controller = new AIAnalysisController(
                answeringWithConfidence(0.30), SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        controller.processTicket(ticket);

        assertNotNull(ticket.getAiAnalysis());
        assertEquals(TicketStatus.UNDER_REVIEW, ticket.getStatus());
    }

    @Test
    public void processTicket_gatewayFails_noAnalysisIsStored() {
        AIServiceGateway failing = (title, description, category) -> {
            throw new AIServiceException("AI is down");
        };
        AIAnalysisController controller =
                new AIAnalysisController(failing, SHORT_TIMEOUT_MILLIS, TWO_RETRIES);
        Ticket ticket = newTicket();

        controller.processTicket(ticket);

        assertNull(ticket.getAiAnalysis());
    }
}