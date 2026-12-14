package com.example.campusfix.ui.student;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;

import androidx.annotation.AttrRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.res.ResourcesCompat;

import com.example.campusfix.R;
import com.google.android.material.color.MaterialColors;

/**
 * Five stops from "Reported" to "Done". The stop a ticket is at is a yellow dot with a navy ring;
 * the stops before it are filled, the ones after it are empty.
 */
public class StatusLine extends View {

    private static final int[] LABELS = {
            R.string.status_line_reported,
            R.string.status_line_review,
            R.string.status_line_assigned,
            R.string.status_line_working,
            R.string.status_line_done
    };
    private static final int STOP_COUNT = 5;
    private static final long FILL_MILLIS = 450L;

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Typeface regular;
    private final Typeface strong;
    private final float density;

    private int stop;
    private float filled;
    private boolean hasAnimated;
    private ValueAnimator animator;

    public StatusLine(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        regular = ResourcesCompat.getFont(context, R.font.barlow_medium);
        strong = ResourcesCompat.getFont(context, R.font.barlow_semibold);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(12 * context.getResources().getDisplayMetrics().scaledDensity);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeWidth(3 * density);
    }

    /** Maps a ticket status to its stop; returns -1 for a rejected ticket, which has no line. */
    static int stopFor(String status) {
        switch (status == null ? "" : status) {
            case "UNDER_REVIEW":
            case "REOPENED": return 1;
            case "ASSIGNED": return 2;
            case "IN_PROGRESS": return 3;
            case "RESOLVED":
            case "CLOSED": return 4;
            case "REJECTED": return -1;
            case "REPORTED":
            default: return 0;
        }
    }

    /** Shows the line for this status; the fill animates the first time only. */
    public void setStatus(String status) {
        int target = stopFor(status);
        if (target < 0) {
            setVisibility(GONE);
            return;
        }
        setVisibility(VISIBLE);
        stop = target;
        setContentDescription(getContext().getString(R.string.status_line_description,
                stop + 1, getContext().getString(LABELS[stop])));

        if (animator != null) {
            animator.cancel();
        }
        if (!hasAnimated && target > 0 && ValueAnimator.areAnimatorsEnabled()) {
            hasAnimated = true;
            animator = ValueAnimator.ofFloat(0f, target);
            animator.setDuration(FILL_MILLIS);
            animator.setInterpolator(new PathInterpolator(0.32f, 0.72f, 0f, 1f));
            animator.addUpdateListener(a -> {
                filled = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        } else {
            hasAnimated = true;
            filled = target;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int height = (int) (60 * density);
        setMeasuredDimension(resolveSize(getSuggestedMinimumWidth(), widthSpec), height);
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
        float pad = 28 * density;
        float step = (getWidth() - 2 * pad) / (STOP_COUNT - 1);
        float cy = 14 * density;

        int navy = color(com.google.android.material.R.attr.colorPrimary);
        int empty = color(com.google.android.material.R.attr.colorOutlineVariant);
        int accent = color(com.google.android.material.R.attr.colorTertiary);
        int surface = color(com.google.android.material.R.attr.colorSurface);
        int ink = color(com.google.android.material.R.attr.colorOnSurface);
        int muted = color(com.google.android.material.R.attr.colorOnSurfaceVariant);

        // The line: empty track first, then the filled part on top.
        linePaint.setColor(empty);
        canvas.drawLine(pad, cy, pad + step * (STOP_COUNT - 1), cy, linePaint);
        linePaint.setColor(navy);
        canvas.drawLine(pad, cy, pad + step * filled, cy, linePaint);

        for (int i = 0; i < STOP_COUNT; i++) {
            float cx = pad + step * i;
            dotPaint.setStyle(Paint.Style.FILL);
            if (i < stop) {
                dotPaint.setColor(navy);
                canvas.drawCircle(cx, cy, 6 * density, dotPaint);
            } else if (i == stop) {
                dotPaint.setColor(navy);
                canvas.drawCircle(cx, cy, 11 * density, dotPaint);
                dotPaint.setColor(surface);
                canvas.drawCircle(cx, cy, 9 * density, dotPaint);
                dotPaint.setColor(accent);
                canvas.drawCircle(cx, cy, 7 * density, dotPaint);
            } else {
                dotPaint.setColor(surface);
                canvas.drawCircle(cx, cy, 6 * density, dotPaint);
                dotPaint.setStyle(Paint.Style.STROKE);
                dotPaint.setStrokeWidth(2 * density);
                dotPaint.setColor(empty);
                canvas.drawCircle(cx, cy, 5 * density, dotPaint);
            }

            textPaint.setTypeface(i == stop ? strong : regular);
            textPaint.setColor(i == stop ? ink : muted);
            canvas.drawText(getContext().getString(LABELS[i]), cx, cy + 34 * density, textPaint);
        }
    }

    private int color(@AttrRes int attr) {
        return MaterialColors.getColor(getContext(), attr, Color.BLACK);
    }
}