package com.example.campusfix.ui.common;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Keeps a screen clear of the system bars and the keyboard, and scrolls the field that is
 * being edited into view as soon as the keyboard opens.
 */
public final class KeyboardInsets {

    /** Extra space kept visible under the field, so its error or helper text shows too. */
    private static final int EXTRA_DP = 48;

    private KeyboardInsets() {
    }

    /**
     * Pads the view for the system bars and the keyboard, and scrolls the focused field into
     * view when the keyboard opens.
     *
     * @param root the view that sits above the scrolling content
     */
    public static void apply(View root) {
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            if (insets.isVisible(WindowInsetsCompat.Type.ime())) {
                showFocusedFieldAfterLayout(view);
            }
            return insets;
        });
    }

    /** Waits for the layout that the new padding causes, then scrolls the focused field into view. */
    private static void showFocusedFieldAfterLayout(View root) {
        ViewTreeObserver observer = root.getViewTreeObserver();
        if (!observer.isAlive()) {
            return;
        }
        observer.addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                if (root.getViewTreeObserver().isAlive()) {
                    root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                }
                View focused = root.findFocus();
                if (focused == null) {
                    return;
                }
                int extra = Math.round(
                        EXTRA_DP * focused.getResources().getDisplayMetrics().density);
                focused.requestRectangleOnScreen(
                        new Rect(0, 0, focused.getWidth(), focused.getHeight() + extra), false);
            }
        });
    }
}