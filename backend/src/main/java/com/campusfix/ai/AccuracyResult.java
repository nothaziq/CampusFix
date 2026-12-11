package com.campusfix.ai;

/**
 * How often the AI agreed with the human label.
 *
 * @param total   how many reports were checked
 * @param correct how many the AI put in the labelled category
 * @param percent correct as a percentage of total, rounded to one decimal
 */
public record AccuracyResult(int total, int correct, double percent) {

    /** The proposal's objective: the AI agrees with a human on at least 80% of reports. */
    public static final double TARGET_PERCENT = 80.0;

    /** @return true if the result reaches the 80% target */
    public boolean meetsTarget() {
        return percent >= TARGET_PERCENT;
    }
}
