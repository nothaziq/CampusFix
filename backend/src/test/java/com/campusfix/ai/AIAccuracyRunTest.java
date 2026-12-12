package com.campusfix.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeFalse;

import com.campusfix.entity.Category;
import com.campusfix.gateway.AIServiceGateway;
import com.campusfix.gateway.GeminiAIServiceGateway;
import com.campusfix.gateway.HttpGeminiTransport;
import com.campusfix.gateway.MockAIServiceGateway;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Function;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the AI accuracy check on the 50 labelled sample reports. The AI sees only the title
 * and description, never the label or a category hint, so the score measures the text
 * analysis alone. The Gemini run needs GEMINI_API_KEY and is skipped without it, for
 * example in CI.
 */
public class AIAccuracyRunTest {

    private static final Logger log = LoggerFactory.getLogger(AIAccuracyRunTest.class);
    private static final int SAMPLE_SIZE = 50;

    private static List<SampleReport> sampleReports() throws IOException {
        InputStream csv = AIAccuracyRunTest.class.getResourceAsStream("/ai/sample-reports.csv");
        try (Reader reader = new InputStreamReader(csv, StandardCharsets.UTF_8)) {
            return AIAccuracyChecker.load(reader);
        }
    }

    private static AccuracyResult run(String name, AIServiceGateway gateway) throws IOException {
        List<SampleReport> reports = sampleReports();
        Function<SampleReport, Category> classifier = report ->
                gateway.analyze(report.title(), report.description(), null).getPredictedCategory();
        for (SampleReport report : reports) {
            Category predicted = classifier.apply(report);
            if (predicted != report.label()) {
                log.info("{} mismatch: '{}' labelled {} but predicted {}", name, report.title(),
                        report.label(), predicted);
            }
        }
        AccuracyResult result = AIAccuracyChecker.check(reports, classifier);
        log.info("{} accuracy: {} of {} correct = {}% (target {}%, met: {})", name,
                result.correct(), result.total(), result.percent(),
                AccuracyResult.TARGET_PERCENT, result.meetsTarget());
        return result;
    }

    @Test
    public void mockGateway_fiftySampleReports_accuracyIsMeasured() throws IOException {
        AccuracyResult result = run("Mock", new MockAIServiceGateway());

        assertEquals(SAMPLE_SIZE, result.total());
    }

    @Test
    public void geminiGateway_fiftySampleReports_accuracyIsMeasured() throws IOException {
        String key = System.getenv("GEMINI_API_KEY");
        assumeFalse("GEMINI_API_KEY is not set", key == null || key.isBlank());
        String model = System.getenv().getOrDefault("GEMINI_MODEL", "gemini-3.1-flash-lite");

        AccuracyResult result = run("Gemini " + model,
                new GeminiAIServiceGateway(new HttpGeminiTransport(key, model)));

        assertEquals(SAMPLE_SIZE, result.total());
    }
}
