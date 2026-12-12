package com.example.campusfix.ui.common;

import com.example.campusfix.data.model.TicketSummary;

import java.util.Locale;

/** Turns raw ticket values from the backend into text people can read. */
public final class TicketLabels {

    private TicketLabels() {
    }

    /**
     * Makes a backend word readable, for example "IN_PROGRESS" becomes "In Progress".
     *
     * @param raw the backend value, may be null
     * @return the readable text, or an empty string when there is nothing to show
     */
    public static String readable(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (String word : raw.trim().toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append(' ');
            }
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    /**
     * Joins building, floor and room into one line, leaving out empty parts.
     *
     * @param location the ticket's location, may be null
     * @return for example "Block A, Floor 2, Room 204"
     */
    public static String location(TicketSummary.Location location) {
        if (location == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        append(out, location.getBuilding());
        append(out, location.getFloor());
        append(out, location.getRoom());
        return out.toString();
    }

    private static void append(StringBuilder out, String part) {
        if (part == null || part.trim().isEmpty()) {
            return;
        }
        if (out.length() > 0) {
            out.append(", ");
        }
        out.append(part.trim());
    }
}