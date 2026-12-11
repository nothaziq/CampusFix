package com.campusfix.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.campusfix.entity.Category;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.Test;

public class AIAccuracyCheckerTest {

    private static List<SampleReport> sampleReports() throws IOException {
        InputStream csv = AIAccuracyCheckerTest.class.getResourceAsStream("/ai/sample-reports.csv");
        try (Reader reader = new InputStreamReader(csv, StandardCharsets.UTF_8)) {
            return AIAccuracyChecker.load(reader);
        }
    }

    @Test
    public void load_sampleFile_hasFiftyReportsCoveringEveryCategory() throws IOException {
        List<SampleReport> reports = sampleReports();

        Set<Category> labels = reports.stream().map(SampleReport::label)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Category.class)));
        assertEquals(50, reports.size());
        assertEquals(EnumSet.allOf(Category.class), labels);
    }

    @Test
    public void load_descriptionWithComma_keepsWholeDescription() throws IOException {
        List<SampleReport> reports = AIAccuracyChecker.load(new StringReader(
                "title,description,category\nLeak,Water drips, all day,PLUMBING\n"));

        assertEquals("Water drips, all day", reports.get(0).description());
        assertEquals(Category.PLUMBING, reports.get(0).label());
    }

    @Test
    public void check_classifierAlwaysRight_scoresOneHundredPercent() throws IOException {
        AccuracyResult result = AIAccuracyChecker.check(sampleReports(), SampleReport::label);

        assertEquals(50, result.correct());
        assertEquals(100.0, result.percent(), 0.001);
        assertTrue(result.meetsTarget());
    }

    @Test
    public void check_classifierAlwaysOther_scoresOnlyTheOtherReports() throws IOException {
        AccuracyResult result = AIAccuracyChecker.check(sampleReports(), report -> Category.OTHER);

        assertEquals(3, result.correct());
        assertEquals(6.0, result.percent(), 0.001);
        assertFalse(result.meetsTarget());
    }

    @Test
    public void check_exactlyEightyPercent_meetsTheTarget() {
        List<SampleReport> reports = List.of(
                new SampleReport("a", "a", Category.HVAC), new SampleReport("b", "b", Category.HVAC),
                new SampleReport("c", "c", Category.HVAC), new SampleReport("d", "d", Category.HVAC),
                new SampleReport("e", "e", Category.OTHER));

        AccuracyResult result = AIAccuracyChecker.check(reports, report -> Category.HVAC);

        assertEquals(80.0, result.percent(), 0.001);
        assertTrue(result.meetsTarget());
    }
}
