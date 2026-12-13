package com.campusfix.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeFalse;

import com.campusfix.entity.Category;
import com.campusfix.exception.AIServiceException;
import com.campusfix.gateway.AIServiceGateway;
import com.campusfix.gateway.GeminiAIServiceGateway;
import com.campusfix.gateway.HttpGeminiTransport;
import com.campusfix.gateway.MockAIServiceGateway;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the AI accuracy check on the 50 labelled sample reports. The AI sees only the title
 * and description, never the label or a category hint, so the score measures the text
 * analysis alone. The Gemini run needs GEMINI_API_KEY and is skipped without it, for
 * example in CI. It asks Gemini once per report, pauses between calls and waits when the
 * free-tier rate limit answers HTTP 429.
 */
public class AIAccuracyRunTest {

    private static final Logger log = LoggerFactory.getLogger(AIAccuracyRunTest.class);
    private static final int SAMPLE_SIZE = 50;
    private static final long DEFAULT_PAUSE_MS = 4500;
    private static final long RATE_LIMIT_WAIT_MS = 30_000;
    private static final int RATE_LIMIT_RETRIES = 3;

    private static List<SampleReport> sampleReports() throws IOException {
        InputStream csv = AIAccuracyRunTest.class.getResourceAsStream("/ai/sample-reports.csv");
        try (Reader reader = new InputStreamReader(csv, StandardCharsets.UTF_8)) {
            return AIAccuracyChecker.load(reader);
        }
    }

    /**
     * Asks the gateway once per report and scores the answers. A report the AI could not
     * answer counts as wrong, and is logged.
     */
    private static AccuracyResult run(String name, AIServiceGateway gateway, long pauseMillis)
            throws IOException, InterruptedException {
        List<SampleReport> reports = sampleReports();
        Map<SampleReport, Category> predictions = new IdentityHashMap<>();
        int unanswered = 0;
        for (SampleReport report : reports) {
            Category predicted = ask(gateway, report);
            if (predicted == null) {
                unanswered++;
                log.info("{} no answer: '{}'", name, report.title());
            } else if (predicted != report.label()) {
                log.info("{} mismatch: '{}' labelled {} but predicted {}", name, report.title(),
                        report.label(), predicted);
            }
            predictions.put(report, predicted);
            Thread.sleep(pauseMillis);
        }
        AccuracyResult result = AIAccuracyChecker.check(reports, predictions::get);
        log.info("{} accuracy: {} of {} correct = {}% (target {}%, met: {}), unanswered: {}",
                name, result.correct(), result.total(), result.percent(),
                AccuracyResult.TARGET_PERCENT, result.meetsTarget(), unanswered);
        return result;
    }

    /** One report, retried after a pause while the rate limit says 429. Null if no answer. */
    private static Category ask(AIServiceGateway gateway, SampleReport report)
            throws InterruptedException {
        for (int attempt = 0; attempt <= RATE_LIMIT_RETRIES; attempt++) {
            try {
                return gateway.analyze(report.title(), report.description(), null)
                        .getPredictedCategory();
            } catch (AIServiceException ex) {
                boolean rateLimited = String.valueOf(ex.getMessage()).contains("HTTP 429");
                if (!rateLimited || attempt == RATE_LIMIT_RETRIES) {
                    log.warn("No answer for '{}': {}", report.title(), firstLine(ex));
                    return null;
                }
                log.info("Rate limited, waiting {} s before asking again",
                        RATE_LIMIT_WAIT_MS / 1000);
                Thread.sleep(RATE_LIMIT_WAIT_MS);
            }
        }
        return null;
    }

    private static String firstLine(Exception ex) {
        String message = String.valueOf(ex.getMessage());
        int end = message.indexOf('\n');
        return end < 0 ? message : message.substring(0, end);
    }

    @Test
    public void mockGateway_fiftySampleReports_accuracyIsMeasured() throws Exception {
        AccuracyResult result = run("Mock", new MockAIServiceGateway(), 0);

        assertEquals(SAMPLE_SIZE, result.total());
    }

    @Test
    public void geminiGateway_fiftySampleReports_accuracyIsMeasured() throws Exception {
        String key = System.getenv("GEMINI_API_KEY");
        assumeFalse("GEMINI_API_KEY is not set", key == null || key.isBlank());
        String model = System.getenv().getOrDefault("GEMINI_MODEL", "gemini-3.1-flash-lite");
        long pause = Long.parseLong(
                System.getenv().getOrDefault("GEMINI_PAUSE_MS", String.valueOf(DEFAULT_PAUSE_MS)));

        AccuracyResult result = run("Gemini " + model,
                new GeminiAIServiceGateway(new HttpGeminiTransport(key, model)), pause);

        assertEquals(SAMPLE_SIZE, result.total());
    }
}
