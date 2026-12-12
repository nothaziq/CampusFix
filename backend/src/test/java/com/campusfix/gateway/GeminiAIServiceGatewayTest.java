package com.campusfix.gateway;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Category;
import com.campusfix.entity.Priority;
import com.campusfix.exception.AIServiceException;
import com.google.gson.Gson;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;

public class GeminiAIServiceGatewayTest {

    private static final double DELTA = 0.0001;
    private static final String GOOD_ANSWER = "{\"category\":\"PLUMBING\","
            + "\"priority\":\"HIGH\",\"confidence\":0.92,\"summary\":\"Leaking tap\"}";

    /** Wraps the model's text in the envelope the Gemini API sends back. */
    private static String envelope(String modelText) {
        return new Gson().toJson(Map.of("candidates", List.of(Map.of("content",
                Map.of("parts", List.of(Map.of("text", modelText)))))));
    }

    private static GeminiAIServiceGateway answering(String rawReply) {
        return new GeminiAIServiceGateway(request -> rawReply);
    }

    @Test
    public void analyze_validReply_returnsTheParsedAnalysis() {
        AIAnalysis result = answering(envelope(GOOD_ANSWER))
                .analyze("Leaking tap", "Water drips all day", Category.PLUMBING);

        assertEquals(Category.PLUMBING, result.getPredictedCategory());
        assertEquals(Priority.HIGH, result.getPredictedPriority());
        assertEquals(0.92, result.getConfidence(), DELTA);
        assertEquals("Leaking tap", result.getSummary());
    }

    @Test
    public void analyze_replyInsideACodeFence_stillParses() {
        String fenced = "```json\n" + GOOD_ANSWER + "\n```";

        AIAnalysis result = answering(envelope(fenced)).analyze("Tap", "Drips", null);

        assertEquals(Category.PLUMBING, result.getPredictedCategory());
    }

    @Test
    public void analyze_lowerCaseCategory_isAccepted() {
        String lower = "{\"category\":\"hvac\",\"priority\":\"low\",\"confidence\":0.8}";

        AIAnalysis result = answering(envelope(lower)).analyze("AC", "Warm", null);

        assertEquals(Category.HVAC, result.getPredictedCategory());
        assertEquals(Priority.LOW, result.getPredictedPriority());
    }

    @Test
    public void analyze_unknownCategory_throwsAIServiceException() {
        String bad = "{\"category\":\"GARDENING\",\"priority\":\"LOW\",\"confidence\":0.8}";

        assertThrows(AIServiceException.class,
                () -> answering(envelope(bad)).analyze("Tap", "Drips", null));
    }

    @Test
    public void analyze_confidenceAboveOne_throwsAIServiceException() {
        String bad = "{\"category\":\"PLUMBING\",\"priority\":\"LOW\",\"confidence\":1.5}";

        assertThrows(AIServiceException.class,
                () -> answering(envelope(bad)).analyze("Tap", "Drips", null));
    }

    @Test
    public void analyze_missingConfidence_throwsAIServiceException() {
        String bad = "{\"category\":\"PLUMBING\",\"priority\":\"LOW\"}";

        assertThrows(AIServiceException.class,
                () -> answering(envelope(bad)).analyze("Tap", "Drips", null));
    }

    @Test
    public void analyze_textThatIsNotJson_throwsAIServiceException() {
        assertThrows(AIServiceException.class,
                () -> answering(envelope("Sorry, I cannot help")).analyze("Tap", "Drips", null));
    }

    @Test
    public void analyze_noCandidates_throwsAIServiceException() {
        assertThrows(AIServiceException.class,
                () -> answering("{\"candidates\":[]}").analyze("Tap", "Drips", null));
    }

    @Test
    public void analyze_transportFails_theExceptionReachesTheCaller() {
        GeminiAIServiceGateway gateway = new GeminiAIServiceGateway(request -> {
            throw new AIServiceException("Gemini could not be reached");
        });

        assertThrows(AIServiceException.class, () -> gateway.analyze("Tap", "Drips", null));
    }

    @Test
    public void analyze_sendsTheReportAndAsksForJson() {
        AtomicReference<String> sent = new AtomicReference<>();
        GeminiAIServiceGateway gateway = new GeminiAIServiceGateway(request -> {
            sent.set(request);
            return envelope(GOOD_ANSWER);
        });

        gateway.analyze("Leaking tap", "Water drips all day", Category.PLUMBING);

        assertTrue(sent.get().contains("Leaking tap"));
        assertTrue(sent.get().contains("Water drips all day"));
        assertTrue(sent.get().contains("application/json"));
    }
}