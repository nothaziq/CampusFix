package com.example.campusfix.ui.student;

import static org.junit.Assert.assertEquals;

import com.example.campusfix.R;

import org.junit.Test;

/** The title length rule of the report form (defect D-08), with its boundary. */
public class ReportFormValidatorTest {

    private static String text(int length) {
        return "a".repeat(length);
    }

    @Test
    public void titleError_blank_asksForATitle() {
        assertEquals(R.string.report_error_title_required, ReportFormValidator.titleError(" "));
    }

    @Test
    public void titleError_exactly100Characters_isAccepted() {
        assertEquals(0, ReportFormValidator.titleError(text(ReportFormValidator.TITLE_MAX)));
    }

    @Test
    public void titleError_101Characters_saysTheTitleIsTooLong() {
        assertEquals(R.string.report_error_title_too_long,
                ReportFormValidator.titleError(text(ReportFormValidator.TITLE_MAX + 1)));
    }
}
