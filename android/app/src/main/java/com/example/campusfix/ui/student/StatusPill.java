package com.example.campusfix.ui.student;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.example.campusfix.R;
import com.google.android.material.color.MaterialColors;

/** Shows a ticket status as a coloured pill; shared by the list and the detail screen. */
public final class StatusPill {

    private static final int ICON_GAP_DP = 4;

    private StatusPill() {
    }

    /** @return the readable name of a status such as "IN_PROGRESS" */
    @StringRes
    static int label(String status) {
        switch (status == null ? "" : status) {
            case "UNDER_REVIEW": return R.string.ticket_status_under_review;
            case "ASSIGNED": return R.string.ticket_status_assigned;
            case "IN_PROGRESS": return R.string.ticket_status_in_progress;
            case "RESOLVED": return R.string.ticket_status_resolved;
            case "CLOSED": return R.string.ticket_status_closed;
            case "REOPENED": return R.string.ticket_status_reopened;
            case "REJECTED": return R.string.ticket_status_rejected;
            case "REPORTED":
            default: return R.string.ticket_status_reported;
        }
    }

    /** Sets the text, background, colour and, for finished tickets, a check icon. */
    public static void bind(TextView pill, String status) {
        @DrawableRes int background;
        @AttrRes int textColor;
        boolean done = false;

        switch (status == null ? "" : status) {
            case "UNDER_REVIEW":
            case "ASSIGNED":
            case "IN_PROGRESS":
                background = R.drawable.bg_status_info;
                textColor = com.google.android.material.R.attr.colorOnPrimaryContainer;
                break;
            case "RESOLVED":
            case "CLOSED":
                background = R.drawable.bg_status_success;
                textColor = R.attr.colorOnSuccessContainer;
                done = true;
                break;
            case "REOPENED":
                background = R.drawable.bg_status_warning;
                textColor = R.attr.colorOnWarningContainer;
                break;
            case "REJECTED":
                background = R.drawable.bg_status_error;
                textColor = com.google.android.material.R.attr.colorOnErrorContainer;
                break;
            case "REPORTED":
            default:
                background = R.drawable.bg_status_neutral;
                textColor = com.google.android.material.R.attr.colorOnSurfaceVariant;
                break;
        }

        int color = MaterialColors.getColor(pill, textColor);
        pill.setText(label(status));
        pill.setBackgroundResource(background);
        pill.setTextColor(color);
        pill.setCompoundDrawablesRelativeWithIntrinsicBounds(
                done ? R.drawable.ic_status_done : 0, 0, 0, 0);
        pill.setCompoundDrawableTintList(ColorStateList.valueOf(color));
        pill.setCompoundDrawablePadding(
                Math.round(ICON_GAP_DP * pill.getResources().getDisplayMetrics().density));
    }
}