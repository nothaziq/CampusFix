package com.example.campusfix.ui.common;

import androidx.annotation.DrawableRes;

import com.example.campusfix.R;

/** Picks the icon for a status on the ticket timeline. */
public final class TimelineIcon {

    private TimelineIcon() {
    }

    /**
     * @param status a backend status such as "IN_PROGRESS", may be null
     * @return the icon for that status, or the "reported" icon for anything unknown
     */
    @DrawableRes
    public static int of(String status) {
        switch (status == null ? "" : status) {
            case "UNDER_REVIEW": return R.drawable.ic_timeline_review;
            case "ASSIGNED": return R.drawable.ic_timeline_assigned;
            case "IN_PROGRESS": return R.drawable.ic_timeline_progress;
            case "RESOLVED": return R.drawable.ic_timeline_resolved;
            case "CLOSED": return R.drawable.ic_timeline_closed;
            case "REOPENED": return R.drawable.ic_timeline_reopened;
            case "REJECTED": return R.drawable.ic_timeline_rejected;
            case "REPORTED":
            default: return R.drawable.ic_timeline_reported;
        }
    }
}