package com.campusfix.entity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class AIAnalysisTest {

    @Test
    public void constructor_validValues_storesThem() {
        AIAnalysis analysis = new AIAnalysis(Category.PLUMBING, Priority.MEDIUM, 0.86,
                "Leaking tap, needs plumber");

        assertEquals(Category.PLUMBING, analysis.getPredictedCategory());
        assertEquals(Priority.MEDIUM, analysis.getPredictedPriority());
        assertEquals(0.86, analysis.getConfidence(), 0.0001);
        assertEquals("Leaking tap, needs plumber", analysis.getSummary());
        assertNull(analysis.getDuplicateOfId());
    }

    @Test
    public void constructor_confidenceAtBothEnds_isAccepted() {
        assertEquals(0.0,
                new AIAnalysis(Category.OTHER, Priority.LOW, 0.0, null).getConfidence(), 0.0);
        assertEquals(1.0,
                new AIAnalysis(Category.OTHER, Priority.LOW, 1.0, null).getConfidence(), 0.0);
    }

    @Test
    public void constructor_confidenceBelowZero_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new AIAnalysis(Category.OTHER, Priority.LOW, -0.01, null));
    }

    @Test
    public void constructor_confidenceAboveOne_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new AIAnalysis(Category.OTHER, Priority.LOW, 1.01, null));
    }

    @Test
    public void constructor_missingCategory_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new AIAnalysis(null, Priority.LOW, 0.5, null));
    }
}