package com.example.campusfix.ui.student;

import androidx.annotation.StringRes;

import com.example.campusfix.R;

/** Checks the report form. Each method returns an error string id, or 0 when the value is fine. */
public final class ReportFormValidator {

    public static final int TITLE_MAX = 100;
    public static final int DESCRIPTION_MAX = 2000;

    private ReportFormValidator() {
    }

    @StringRes
    public static int titleError(String title) {
        if (isBlank(title)) {
            return R.string.report_error_title_required;
        }
        if (title.trim().length() > TITLE_MAX) {
            return R.string.report_error_title_too_long;
        }
        return 0;
    }

    @StringRes
    public static int descriptionError(String description) {
        if (isBlank(description)) {
            return R.string.report_error_description_required;
        }
        if (description.trim().length() > DESCRIPTION_MAX) {
            return R.string.report_error_description_too_long;
        }
        return 0;
    }

    @StringRes
    public static int buildingError(String building) {
        return isBlank(building) ? R.string.report_error_building_required : 0;
    }

    @StringRes
    public static int floorError(String floor) {
        return isBlank(floor) ? R.string.report_error_floor_required : 0;
    }

    @StringRes
    public static int roomError(String room) {
        return isBlank(room) ? R.string.report_error_room_required : 0;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}