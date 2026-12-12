package com.campusfix.gateway;

import com.campusfix.entity.AIAnalysis;
import com.campusfix.entity.Category;
import com.campusfix.exception.AIServiceException;

/**
 * The one door through which the app asks an AI about a report. A rule-based mock and a
 * Gemini implementation sit behind it (docs/decisions.md, decision 15), so the rest of the
 * app never depends on a particular AI service.
 */
public interface AIServiceGateway {

    /**
     * Reads a report and predicts what it is about.
     *
     * @param title the report title
     * @param description the report description
     * @param studentCategory the category the student picked; a hint only, may be null
     * @return the prediction; never null
     * @throws AIServiceException if the service cannot answer
     */
    AIAnalysis analyze(String title, String description, Category studentCategory);
}