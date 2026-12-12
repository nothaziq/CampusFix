package com.example.campusfix.ui.student;

/** Turns the text in the category dropdown into the backend's category name. */
public final class ReportCategory {

    /** Same order as the report_category_options string array. */
    private static final String[] API_VALUES = {
            "ELECTRICAL", "PLUMBING", "NETWORK_IT", "HVAC",
            "FURNITURE", "CLEANING", "SECURITY", "OTHER"
    };

    private static final String DEFAULT_VALUE = "OTHER";

    private ReportCategory() {
    }

    /**
     * The backend requires a category but the form does not, so no choice means OTHER.
     * The AI predicts the real category afterwards.
     *
     * @param label the dropdown text, may be empty
     * @param labels the dropdown options
     * @return the backend category name
     */
    public static String apiValueFor(String label, String[] labels) {
        for (int i = 0; i < labels.length && i < API_VALUES.length; i++) {
            if (labels[i].equals(label)) {
                return API_VALUES[i];
            }
        }
        return DEFAULT_VALUE;
    }
}