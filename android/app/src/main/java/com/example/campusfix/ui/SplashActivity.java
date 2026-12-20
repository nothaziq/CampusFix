package com.example.campusfix.ui;

import android.Manifest;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.animation.DecelerateInterpolator;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.campusfix.R;
import com.example.campusfix.ui.auth.LoginActivity;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/**
 * The first screen: the CampusFix logo, name and tagline with a loading bar. When the bar is
 * full it asks, on Android 17 and newer, for permission to reach the local network (the
 * backend runs on a laptop on the same Wi-Fi), then opens the login screen, which goes
 * straight to the home screen of a user who is already signed in.
 */
public class SplashActivity extends AppCompatActivity {

    /** How long the loading bar takes to fill. */
    private static final long SHOW_MILLIS = 1200L;
    private static final int FULL = 100;
    /** The first Android version that blocks local network access without a permission. */
    private static final int LOCAL_NETWORK_SDK = 37;

    private ValueAnimator loading;

    /** Opens the login screen whether the user allows or denies the permission. */
    private final ActivityResultLauncher<String> localNetworkRequest =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> openLogin());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        LinearProgressIndicator bar = findViewById(R.id.splashProgress);
        loading = ValueAnimator.ofInt(0, FULL);
        loading.setDuration(SHOW_MILLIS);
        loading.setInterpolator(new DecelerateInterpolator());
        loading.addUpdateListener(animation -> bar.setProgress((int) animation.getAnimatedValue()));
        loading.addListener(new android.animation.AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(android.animation.Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (!cancelled) {
                    continueAfterLoading();
                }
            }
        });
        loading.start();
    }

    /** Asks for local network access when this Android version needs it, else opens login. */
    private void continueAfterLoading() {
        if (needsLocalNetworkPermission()) {
            localNetworkRequest.launch(Manifest.permission.ACCESS_LOCAL_NETWORK);
        } else {
            openLogin();
        }
    }

    private boolean needsLocalNetworkPermission() {
        return Build.VERSION.SDK_INT >= LOCAL_NETWORK_SDK
                && checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK)
                != PackageManager.PERMISSION_GRANTED;
    }

    private void openLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    @Override
    protected void onDestroy() {
        // Leaving or rotating the splash stops the timer, so login never opens twice.
        if (loading != null) {
            loading.cancel();
        }
        super.onDestroy();
    }
}