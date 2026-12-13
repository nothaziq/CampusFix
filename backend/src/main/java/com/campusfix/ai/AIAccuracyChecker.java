package com.campusfix.ai;

import com.campusfix.entity.Category;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Measures how often the AI's predicted category matches the category a person chose, on a
 * set of labelled sample reports (the proposal's objective: at least 80% of 50 reports).
 * The classifier is passed in, so the same check runs on the mock gateway in tests and on
 * the real Gemini gateway when it is configured.
 */
public final class AIAccuracyChecker {

    private static final double PERCENT = 100.0;
    private static final double ROUND_TO_ONE_DECIMAL = 10.0;

    private AIAccuracyChecker() {
    }

    /**
     * Reads labelled reports from CSV with the header {@code title,description,category}.
     * The title must not contain a comma; the description may, because the category is the
     * last column and everything between the first and last comma is the description.
     *
     * @param csv the CSV text
     * @return the reports in file order
     * @throws IOException if the text cannot be read
     * @throws IllegalArgumentException if a line has fewer than three columns or an unknown
     *                                  category
     */
    public static List<SampleReport> load(Reader csv) throws IOException {
        try (BufferedReader lines = new BufferedReader(csv)) {
            return lines.lines()
                    .skip(1)
                    .filter(line -> !line.isBlank())
                    .map(AIAccuracyChecker::parse)
                    .toList();
        }
    }

    /**
     * Runs the classifier on every report and counts how often it matches the label.
     *
     * @param reports    the labelled reports; must not be empty
     * @param classifier returns the AI's category for one report
     * @return the number correct and the percentage
     * @throws IllegalArgumentException if there are no reports
     */
    public static AccuracyResult check(List<SampleReport> reports,
                                       Function<SampleReport, Category> classifier) {
        if (reports == null || reports.isEmpty()) {
            throw new IllegalArgumentException("At least one sample report is needed");
        }
        int correct = (int) reports.stream()
                .filter(report -> report.label() == classifier.apply(report))
                .count();
        double percent = Math.round(correct * PERCENT / reports.size() * ROUND_TO_ONE_DECIMAL)
                / ROUND_TO_ONE_DECIMAL;
        return new AccuracyResult(reports.size(), correct, percent);
    }

    private static SampleReport parse(String line) {
        int firstComma = line.indexOf(',');
        int lastComma = line.lastIndexOf(',');
        if (firstComma < 0 || firstComma == lastComma) {
            throw new IllegalArgumentException("Expected title,description,category: " + line);
        }
        String title = line.substring(0, firstComma).trim();
        String description = line.substring(firstComma + 1, lastComma).trim();
        Category label = Category.valueOf(line.substring(lastComma + 1).trim()
                .toUpperCase(Locale.ROOT));
        return new SampleReport(title, description, label);
    }
}
