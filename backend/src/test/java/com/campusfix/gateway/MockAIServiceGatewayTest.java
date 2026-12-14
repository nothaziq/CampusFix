package com.campusfix.gateway;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.campusfix.ai.AIAccuracyChecker;
import com.campusfix.ai.AccuracyResult;
import com.campusfix.ai.SampleReport;
import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Category;
import com.campusfix.entity.Priority;
import com.campusfix.exception.AIServiceException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.Test;

public class MockAIServiceGatewayTest {

    private static final double CONFIDENT = 0.70;
    private final MockAIServiceGateway gateway = new MockAIServiceGateway();

    @Test
    public void analyze_clearElectricalReport_predictsElectrical() {
        AIAnalysis result = gateway.analyze("Sparking socket",
                "The wall socket near the window sparks when a charger is plugged in", null);

        assertEquals(Category.ELECTRICAL, result.getPredictedCategory());
    }

    @Test
    public void analyze_clearReport_isConfident() {
        AIAnalysis result = gateway.analyze("Leaking tap",
                "The tap in the first floor washroom drips all day", null);

        assertEquals(Category.PLUMBING, result.getPredictedCategory());
        assertTrue(result.getConfidence() >= CONFIDENT);
    }

    @Test
    public void analyze_unrecognisedReport_isOtherWithLowConfidence() {
        AIAnalysis result = gateway.analyze("Parking space request",
                "Ask for more bike parking near Block A", null);

        assertEquals(Category.OTHER, result.getPredictedCategory());
        assertTrue(result.getConfidence() < CONFIDENT);
    }

    @Test
    public void analyze_sparkingWires_isCritical() {
        AIAnalysis result = gateway.analyze("Sparking socket",
                "Wires are visible and the socket sparks", null);

        assertEquals(Priority.CRITICAL, result.getPredictedPriority());
    }

    @Test
    public void analyze_minorRequest_isLowPriority() {
        AIAnalysis result = gateway.analyze("Parking space request",
                "Ask for more bike parking near Block A", null);

        assertEquals(Priority.LOW, result.getPredictedPriority());
    }

    @Test
    public void analyze_tieBetweenCategories_prefersStudentCategoryWithLowConfidence() {
        AIAnalysis result = gateway.analyze("Broken thing", "light and tap", Category.PLUMBING);

        assertEquals(Category.PLUMBING, result.getPredictedCategory());
        assertTrue(result.getConfidence() < CONFIDENT);
    }

    @Test
    public void analyze_summary_isShortAndKeepsTheTitle() {
        String longText = "x".repeat(1000);

        AIAnalysis result = gateway.analyze("Broken chair", longText, null);

        assertTrue(result.getSummary().startsWith("Broken chair"));
        assertTrue(result.getSummary().length() <= 200);
    }

    @Test(expected = AIServiceException.class)
    public void analyze_blankReport_throwsAIServiceException() {
        gateway.analyze(" ", null, null);
    }

    @Test
    public void analyze_sampleReports_meetsTheEightyPercentTarget() throws IOException {
        InputStream csv = MockAIServiceGatewayTest.class.getResourceAsStream("/ai/sample-reports.csv");
        List<SampleReport> reports;
        try (Reader reader = new InputStreamReader(csv, StandardCharsets.UTF_8)) {
            reports = AIAccuracyChecker.load(reader);
        }

        AccuracyResult result = AIAccuracyChecker.check(reports,
                r -> gateway.analyze(r.title(), r.description(), null).getPredictedCategory());

        assertTrue("accuracy was " + result.percent(), result.meetsTarget());
    }

    @Test
    public void analyze_descriptionSameAsTitle_summaryDoesNotRepeatIt() {
        AIAnalysis result = gateway.analyze("Leaking", "leaking ", Category.PLUMBING);

        assertEquals("Leaking", result.getSummary());
    }
}
