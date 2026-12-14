package com.example.campusfix.ui;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campusfix.R;
import com.example.campusfix.ui.auth.LoginActivity;
import com.google.android.material.progressindicator.LinearProgressIndicator;

/**
 * The first screen: the CampusFix logo, name and tagline with a loading bar. When the bar is
 * full it opens the login screen, which goes straight to the home screen of a user who is
 * already signed in.
 */
public class SplashActivity extends AppCompatActivity {

    /** How long the loading bar takes to fill. */
    private static final long SHOW_MILLIS = 1200L;
    private static final int FULL = 100;

    private ValueAnimator loading;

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
                    openLogin();
                }
            }
        });
        loading.start();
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
