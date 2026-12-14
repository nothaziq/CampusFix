package com.example.campusfix.ui.common;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.EditText;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputLayout;

/**
 * Keeps a form usable while the on-screen keyboard is open.
 *
 * <p>The screens draw edge to edge, so Android no longer resizes them or scrolls the focused
 * field above the keyboard. This helper pads the screen by the system bars and the keyboard,
 * then scrolls the focused field into view, both when the keyboard opens and when the focus
 * moves to another field while the keyboard stays open.
 */
public final class ImeInsets {

    /** Space kept visible above the focused field, so its label stays on screen. */
    private static final int EXTRA_TOP_DP = 32;

    /** Space kept visible below the focused field, for its error text and counter. */
    private static final int EXTRA_BOTTOM_DP = 24;

    private ImeInsets() {
    }

    /**
     * Applies the system bar and keyboard insets as padding on {@code root} and keeps the
     * focused field visible. Call it once, after {@code setContentView}.
     */
    public static void apply(View root) {
        final boolean[] keyboardVisible = {false};

        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            int oldBottom = view.getPaddingBottom();
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);

            boolean visible = insets.isVisible(WindowInsetsCompat.Type.ime());
            keyboardVisible[0] = visible;
            if (visible && oldBottom != bars.bottom) {
                scrollFocusedAfterLayout(view);
            }
            return insets;
        });

        root.getViewTreeObserver().addOnGlobalFocusChangeListener((oldFocus, newFocus) -> {
            if (keyboardVisible[0] && newFocus instanceof EditText) {
                newFocus.post(() -> scrollIntoView(newFocus));
            }
        });
    }

    /** Waits for the layout pass that follows the new padding, then scrolls to the focus. */
    private static void scrollFocusedAfterLayout(View root) {
        root.getViewTreeObserver().addOnGlobalLayoutListener(
                new ViewTreeObserver.OnGlobalLayoutListener() {
                    @Override
                    public void onGlobalLayout() {
                        ViewTreeObserver observer = root.getViewTreeObserver();
                        if (observer.isAlive()) {
                            observer.removeOnGlobalLayoutListener(this);
                        }
                        View focused = root.findFocus();
                        if (focused != null) {
                            scrollIntoView(focused);
                        }
                    }
                });
    }

    /** Asks the parent scroll view to show the field, its label above and its error below. */
    private static void scrollIntoView(View focused) {
        View target = focused;
        ViewParent parent = focused.getParent();
        while (parent != null) {
            if (parent instanceof TextInputLayout) {
                target = (View) parent;
                break;
            }
            parent = parent.getParent();
        }
        float density = focused.getResources().getDisplayMetrics().density;
        Rect rect = new Rect(
                0,
                -Math.round(EXTRA_TOP_DP * density),
                target.getWidth(),
                target.getHeight() + Math.round(EXTRA_BOTTOM_DP * density));
        target.requestRectangleOnScreen(rect, false);
    }
}