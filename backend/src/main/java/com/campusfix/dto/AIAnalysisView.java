package com.campusfix.dto;

/** The AI's suggestion for a ticket, as the detail screen shows it. */
public record AIAnalysisView(
        String predictedCategory,
        String predictedPriority,
        double confidence,
        String summary) {
}