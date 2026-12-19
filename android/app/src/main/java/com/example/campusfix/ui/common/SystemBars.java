package com.example.campusfix.ui.common;

import android.app.Activity;
import android.app.Application;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.example.campusfix.ui.SplashActivity;

/**
 * Keeps the status bar and navigation bar icons readable in light and in dark mode.
 *
 * <p>The screens draw edge to edge, so the bars are transparent and the screen background shows
 * behind them. In light mode that background is light, so the icons must be dark; in dark mode
 * it is dark, so the icons must be light. The splash screen is always navy, so it always uses
 * light icons. Register once with {@link #install(Application)}; every screen is handled each
 * time it comes to the front, so a switch between light and dark mode is picked up too.
 */
public final class SystemBars implements Application.ActivityLifecycleCallbacks {

    private SystemBars() {
    }

    /** Starts watching every screen of the app. Call it once from the Application class. */
    public static void install(Application application) {
        application.registerActivityLifecycleCallbacks(new SystemBars());
    }

    /**
     * @param uiMode the {@code uiMode} field of a Configuration
     * @return true when the phone is in dark mode
     */
    static boolean isNight(int uiMode) {
        return (uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static void apply(Activity activity) {
        boolean darkBackground = activity instanceof SplashActivity
                || isNight(activity.getResources().getConfiguration().uiMode);
        Window window = activity.getWindow();
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(window, window.getDecorView());
        controller.setAppearanceLightStatusBars(!darkBackground);
        controller.setAppearanceLightNavigationBars(!darkBackground);
    }

    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        apply(activity);
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) {
    }

    @Override
    public void onActivityPaused(@NonNull Activity activity) {
    }

    @Override
    public void onActivityStopped(@NonNull Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
    }
}