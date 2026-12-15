package com.example.campusfix.ui.common;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.AttrRes;
import androidx.annotation.DrawableRes;

import com.example.campusfix.R;
import com.google.android.material.color.MaterialColors;

/** Shows a ticket's priority as a coloured pill, and hides the pill when there is no priority. */
public final class PriorityPill {

    private static final int ICON_GAP_DP = 4;

    private PriorityPill() {
    }

    /**
     * Sets the text, flag icon, background and colour of the pill, or hides it.
     *
     * @param pill     the view that shows the priority
     * @param priority one of LOW, MEDIUM, HIGH or CRITICAL; anything else hides the pill
     */
    public static void bind(TextView pill, String priority) {
        @DrawableRes int background;
        @AttrRes int textColor;

        switch (priority == null ? "" : priority) {
            case "LOW":
                background = R.drawable.bg_status_neutral;
                textColor = com.google.android.material.R.attr.colorOnSurfaceVariant;
                break;
            case "MEDIUM":
                background = R.drawable.bg_status_info;
                textColor = com.google.android.material.R.attr.colorOnPrimaryContainer;
                break;
            case "HIGH":
                background = R.drawable.bg_status_warning;
                textColor = R.attr.colorOnWarningContainer;
                break;
            case "CRITICAL":
                background = R.drawable.bg_status_error;
                textColor = com.google.android.material.R.attr.colorOnErrorContainer;
                break;
            default:
                pill.setText("");
                pill.setVisibility(View.GONE);
                return;
        }

        int color = MaterialColors.getColor(pill, textColor);
        pill.setText(pill.getContext().getString(
                R.string.staff_priority_format, TicketLabels.readable(priority)));
        pill.setBackgroundResource(background);
        pill.setTextColor(color);
        pill.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_priority_flag, 0, 0, 0);
        pill.setCompoundDrawableTintList(ColorStateList.valueOf(color));
        pill.setCompoundDrawablePadding(
                Math.round(ICON_GAP_DP * pill.getResources().getDisplayMetrics().density));
        pill.setVisibility(View.VISIBLE);
    }
}