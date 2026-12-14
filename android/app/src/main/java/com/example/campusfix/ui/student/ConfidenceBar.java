package com.example.campusfix.ui.student;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;

import androidx.annotation.AttrRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.color.MaterialColors;

/** A thin bar showing how sure the AI is, with a tick at the 70% mark. */
public class ConfidenceBar extends View {

    private static final float THRESHOLD = 0.70f;
    private static final long FILL_MILLIS = 450L;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float density;

    private float value;
    private float shown;
    private boolean hasAnimated;
    private ValueAnimator animator;

    public ConfidenceBar(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** @param confidence a number from 0 to 1 */
    public void setValue(float confidence) {
        value = Math.max(0f, Math.min(1f, confidence));
        if (animator != null) {
            animator.cancel();
        }
        if (!hasAnimated && ValueAnimator.areAnimatorsEnabled()) {
            hasAnimated = true;
            animator = ValueAnimator.ofFloat(0f, value);
            animator.setDuration(FILL_MILLIS);
            animator.setInterpolator(new PathInterpolator(0.32f, 0.72f, 0f, 1f));
            animator.addUpdateListener(a -> {
                shown = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        } else {
            hasAnimated = true;
            shown = value;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(resolveSize(getSuggestedMinimumWidth(), widthSpec),
                (int) (18 * density));
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) {
            animator.cancel();
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float width = getWidth();
        float barHeight = 8 * density;
        float top = (getHeight() - barHeight) / 2f;
        float radius = barHeight / 2f;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color(com.google.android.material.R.attr.colorOutlineVariant));
        rect.set(0, top, width, top + barHeight);
        canvas.drawRoundRect(rect, radius, radius, paint);

        boolean sure = value >= THRESHOLD;
        paint.setColor(color(sure
                ? androidx.appcompat.R.attr.colorPrimary
                : com.google.android.material.R.attr.colorTertiary));
        rect.set(0, top, Math.max(barHeight, width * shown), top + barHeight);
        canvas.drawRoundRect(rect, radius, radius, paint);

        paint.setColor(color(com.google.android.material.R.attr.colorOnSurface));
        float x = width * THRESHOLD;
        rect.set(x - density, 0, x + density, getHeight());
        canvas.drawRect(rect, paint);
    }

    private int color(@AttrRes int attr) {
        return MaterialColors.getColor(getContext(), attr, Color.BLACK);
    }
}