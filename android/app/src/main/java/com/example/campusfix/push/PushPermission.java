package com.example.campusfix.push;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

/**
 * Asks for the notification permission that Android 13 (API 33) and newer need before an
 * app may show notifications. Older versions allow notifications without asking.
 */
public final class PushPermission {

    private static final int REQUEST_CODE = 4301;

    private PushPermission() {
    }

    /**
     * Shows the system permission dialog once, if this Android version needs it and the user
     * has not answered yet. If the user refuses, the in-app notifications list still works.
     *
     * @param activity the screen the dialog is shown over
     */
    public static void requestIfNeeded(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        ActivityCompat.requestPermissions(activity,
                new String[] {Manifest.permission.POST_NOTIFICATIONS}, REQUEST_CODE);
    }
}
