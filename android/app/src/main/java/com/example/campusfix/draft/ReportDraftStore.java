package com.example.campusfix.data.draft;

import android.content.Context;
import android.content.SharedPreferences;

/** Keeps what a student typed on the report screen, one draft per user. */
public class ReportDraftStore {

    private static final String PREFS_PREFIX = "campusfix_report_draft_";
    private static final String KEY_HAS_DRAFT = "has_draft";
    private static final String KEY_TITLE = "title";
    private static final String KEY_DESCRIPTION = "description";
    private static final String KEY_BUILDING = "building";
    private static final String KEY_FLOOR = "floor";
    private static final String KEY_ROOM = "room";
    private static final String KEY_CATEGORY = "category";

    private final SharedPreferences prefs;

    public ReportDraftStore(Context context, long userId) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_PREFIX + userId, Context.MODE_PRIVATE);
    }

    /** Saves the draft. A draft with nothing typed in it removes any earlier one. */
    public void save(Draft draft) {
        if (draft.isEmpty()) {
            clear();
            return;
        }
        prefs.edit()
                .putBoolean(KEY_HAS_DRAFT, true)
                .putString(KEY_TITLE, draft.title)
                .putString(KEY_DESCRIPTION, draft.description)
                .putString(KEY_BUILDING, draft.building)
                .putString(KEY_FLOOR, draft.floor)
                .putString(KEY_ROOM, draft.room)
                .putString(KEY_CATEGORY, draft.category)
                .apply();
    }

    /** @return the saved draft, or null when there is none */
    public Draft load() {
        if (!prefs.getBoolean(KEY_HAS_DRAFT, false)) {
            return null;
        }
        return new Draft(
                prefs.getString(KEY_TITLE, ""),
                prefs.getString(KEY_DESCRIPTION, ""),
                prefs.getString(KEY_BUILDING, ""),
                prefs.getString(KEY_FLOOR, ""),
                prefs.getString(KEY_ROOM, ""),
                prefs.getString(KEY_CATEGORY, ""));
    }

    /** Deletes the draft, for example after the report was sent. */
    public void clear() {
        prefs.edit().clear().apply();
    }

    /** The text fields of the report form. */
    public static final class Draft {
        public final String title;
        public final String description;
        public final String building;
        public final String floor;
        public final String room;
        public final String category;

        public Draft(String title, String description, String building,
                     String floor, String room, String category) {
            this.title = nullToEmpty(title);
            this.description = nullToEmpty(description);
            this.building = nullToEmpty(building);
            this.floor = nullToEmpty(floor);
            this.room = nullToEmpty(room);
            this.category = nullToEmpty(category);
        }

        /** @return true when every field is blank */
        public boolean isEmpty() {
            return title.trim().isEmpty() && description.trim().isEmpty()
                    && building.trim().isEmpty() && floor.trim().isEmpty()
                    && room.trim().isEmpty() && category.trim().isEmpty();
        }

        private static String nullToEmpty(String value) {
            return value == null ? "" : value;
        }
    }
}