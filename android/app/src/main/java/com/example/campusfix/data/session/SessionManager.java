package com.example.campusfix.data.session;

import android.content.Context;
import android.content.SharedPreferences;

/** Keeps the login token and basic user details on the phone. */
public class SessionManager {

    private static final String PREFS_NAME = "campusfix_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_ROLE = "role";
    private static final long NO_USER = -1L;

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Saves the details returned by a successful login. */
    public void saveSession(String token, long userId, String fullName, String role) {
        prefs.edit()
                .putString(KEY_TOKEN, token)
                .putLong(KEY_USER_ID, userId)
                .putString(KEY_FULL_NAME, fullName)
                .putString(KEY_ROLE, role)
                .apply();
    }

    /** @return the token, or null if nobody is logged in */
    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    /** @return the user id, or -1 if nobody is logged in */
    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, NO_USER);
    }

    /** @return the user's full name, or null if nobody is logged in */
    public String getFullName() {
        return prefs.getString(KEY_FULL_NAME, null);
    }

    /** @return STUDENT, STAFF or ADMIN, or null if nobody is logged in */
    public String getRole() {
        return prefs.getString(KEY_ROLE, null);
    }

    /** @return true if a token is stored */
    public boolean isLoggedIn() {
        return getToken() != null;
    }

    /** Logs out. The server keeps no session, so deleting the token is enough. */
    public void clear() {
        prefs.edit().clear().apply();
    }
}