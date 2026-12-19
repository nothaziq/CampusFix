package com.example.campusfix.ui.auth;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.example.campusfix.data.session.SessionManager;
import com.example.campusfix.push.PushTokenSender;

/** Logs the user out: stops pushes for this phone, forgets the session, opens Login. */
public final class SignOut {

    private SignOut() {
    }

    /**
     * Removes this phone's push token, clears the session and opens the login screen with
     * nothing left behind it, so Back cannot return to the signed-in screens.
     *
     * @param activity the screen the user logs out from
     */
    public static void now(Activity activity) {
        Context app = activity.getApplicationContext();
        PushTokenSender.forgetToken(app, () -> {
            new SessionManager(app).clear();
            app.startActivity(new Intent(app, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
            activity.finish();
        });
    }
}