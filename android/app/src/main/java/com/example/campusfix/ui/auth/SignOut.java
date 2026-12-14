package com.example.campusfix.ui.auth;

import android.app.Activity;
import android.content.Intent;

import com.example.campusfix.data.session.SessionManager;

/** Logs the user out: forgets the saved session and returns to the login screen. */
public final class SignOut {

    private SignOut() {
    }

    /**
     * Clears the session and opens the login screen with nothing left behind it, so Back
     * cannot return to the signed-in screens.
     *
     * @param activity the screen the user logs out from
     */
    public static void now(Activity activity) {
        new SessionManager(activity).clear();
        activity.startActivity(new Intent(activity, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }
}
