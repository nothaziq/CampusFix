package com.campusfix.entity;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AIAnalysisConfidenceTest {

    private static final double THRESHOLD = 0.70;

    private AIAnalysis analysisWith(double confidence) {
        return new AIAnalysis(Category.PLUMBING, Priority.MEDIUM, confidence, "Leaking tap");
    }

    @Test
    public void isConfident_justBelowThreshold_returnsFalse() {
        assertFalse(analysisWith(0.69).isConfident(THRESHOLD));
    }

    @Test
    public void isConfident_exactlyAtThreshold_returnsTrue() {
        assertTrue(analysisWith(0.70).isConfident(THRESHOLD));
    }

    @Test
    public void isConfident_justAboveThreshold_returnsTrue() {
        assertTrue(analysisWith(0.71).isConfident(THRESHOLD));
    }

    @Test
    public void isConfident_thresholdAboveOne_isRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> analysisWith(0.9).isConfident(1.5));
    }
}