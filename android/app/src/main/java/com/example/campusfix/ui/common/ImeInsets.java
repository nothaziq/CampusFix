package com.example.campusfix.ui.common;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.ScrollView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;

import com.google.android.material.textfield.TextInputLayout;

/**
 * Keeps a form usable while the on-screen keyboard is open.
 *
 * <p>The screens draw edge to edge, so Android no longer resizes them or scrolls the focused
 * field above the keyboard. This helper pads the screen by the system bars and the keyboard,
 * then scrolls the focused field into the area above the keyboard, both when the keyboard
 * opens and when the focus moves to another field while the keyboard stays open.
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
                            // One more frame, so the scroll view has settled after the resize.
                            focused.post(() -> scrollIntoView(focused));
                        }
                    }
                });
    }

    /**
     * Scrolls the nearest scroll view so the field, its label above and its error below sit
     * inside the area that is not covered by the keyboard or the system bars. The scroll view
     * is asked directly, because its own "scroll to this rectangle" ignores the padding that
     * the keyboard adds.
     */
    private static void scrollIntoView(View focused) {
        View target = focused;
        ViewParent parent = focused.getParent();
        ViewGroup scroller = null;
        while (parent != null) {
            if (parent instanceof TextInputLayout && target == focused) {
                target = (View) parent;
            }
            if (parent instanceof NestedScrollView || parent instanceof ScrollView) {
                scroller = (ViewGroup) parent;
                break;
            }
            parent = parent.getParent();
        }
        if (scroller == null) {
            return;
        }

        float density = focused.getResources().getDisplayMetrics().density;
        Rect rect = new Rect(
                0,
                -Math.round(EXTRA_TOP_DP * density),
                target.getWidth(),
                target.getHeight() + Math.round(EXTRA_BOTTOM_DP * density));
        // Now relative to the top edge of the scroll view, with its scroll position applied.
        scroller.offsetDescendantRectToMyCoords(target, rect);

        int visibleTop = scroller.getPaddingTop();
        int visibleBottom = scroller.getHeight() - scroller.getPaddingBottom();

        int dy = 0;
        if (rect.bottom > visibleBottom) {
            dy = rect.bottom - visibleBottom;
        }
        if (rect.top - dy < visibleTop) {
            dy = rect.top - visibleTop;
        }
        if (dy == 0) {
            return;
        }

        if (scroller instanceof NestedScrollView) {
            ((NestedScrollView) scroller).smoothScrollBy(0, dy);
        } else {
            ((ScrollView) scroller).smoothScrollBy(0, dy);
        }
    }
}