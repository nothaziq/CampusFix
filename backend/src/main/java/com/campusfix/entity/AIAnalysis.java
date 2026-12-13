package com.campusfix.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;

/** What the AI made of a report: a predicted category and priority, with a confidence. */
@Entity
public class AIAnalysis {

    private static final int SUMMARY_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long analysisId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category predictedCategory;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority predictedPriority;

    @Column(nullable = false)
    private double confidence;

    @Column(length = SUMMARY_LENGTH)
    private String summary;

    /** Always null: duplicate detection is out of scope (docs/decisions.md). */
    private Long duplicateOfId;

    private LocalDateTime createdAt = LocalDateTime.now();

    /** Needed by JPA. Not for application code. */
    protected AIAnalysis() {
    }

    /**
     * Creates an analysis result.
     *
     * @param predictedCategory what kind of issue the AI thinks it is; must not be null
     * @param predictedPriority how urgent the AI thinks it is; must not be null
     * @param confidence how sure the AI is, from 0.0 to 1.0
     * @param summary a short description of the problem, may be null
     * @throws IllegalArgumentException if a required value is missing or the confidence
     *         is outside 0.0 to 1.0
     */
    public AIAnalysis(Category predictedCategory, Priority predictedPriority,
                      double confidence, String summary) {
        if (predictedCategory == null) {
            throw new IllegalArgumentException("predictedCategory must not be null");
        }
        if (predictedPriority == null) {
            throw new IllegalArgumentException("predictedPriority must not be null");
        }
        if (Double.isNaN(confidence) || confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException(
                    "confidence must be from 0.0 to 1.0 but was " + confidence);
        }
        this.predictedCategory = predictedCategory;
        this.predictedPriority = predictedPriority;
        this.confidence = confidence;
        this.summary = summary;
    }

    /**
     * Tells whether the AI is sure enough for the ticket to be routed automatically.
     *
     * @param threshold the lowest confidence that counts as sure, from 0.0 to 1.0
     * @return true if the confidence is at or above the threshold
     * @throws IllegalArgumentException if the threshold is outside 0.0 to 1.0
     */
    public boolean isConfident(double threshold) {
        if (Double.isNaN(threshold) || threshold < 0.0 || threshold > 1.0) {
            throw new IllegalArgumentException(
                    "threshold must be from 0.0 to 1.0 but was " + threshold);
        }
        return confidence >= threshold;
    }

    /** @return the database id, or null until the analysis has been saved */
    public Long getAnalysisId() { return analysisId; }

    /** @return the category the AI predicted */
    public Category getPredictedCategory() { return predictedCategory; }

    /** @return the priority the AI predicted */
    public Priority getPredictedPriority() { return predictedPriority; }

    /** @return how sure the AI is, from 0.0 to 1.0 */
    public double getConfidence() { return confidence; }

    /** @return the AI's short description of the problem, or null if there is none */
    public String getSummary() { return summary; }

    /** @return always null, because duplicate detection is not built */
    public Long getDuplicateOfId() { return duplicateOfId; }

    /** @return when the analysis was made */
    public LocalDateTime getCreatedAt() { return createdAt; }
}