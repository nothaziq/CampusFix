package com.campusfix.ai;

import com.campusfix.entity.Category;

/**
 * One report written for the AI accuracy check, with the category a person chose for it.
 *
 * @param title       the report title, as a student would type it
 * @param description the report description
 * @param label       the correct category, chosen by a person
 */
public record SampleReport(String title, String description, Category label) {
}
