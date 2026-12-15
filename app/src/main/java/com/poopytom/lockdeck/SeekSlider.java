package com.poopytom.lockdeck;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/** Thin seek slider with a round thumb, colored by the album art. Drag to scrub. */
public class SeekSlider extends View {

    public interface OnSeekListener {
        void onSeek(float fraction);
    }

    private final float dp;
    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumb = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float progress;
    private boolean dragging;
    private float dragFraction;
    private OnSeekListener listener;

    public SeekSlider(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        track.setColor(0x40FFFFFF);
        track.setStrokeCap(Paint.Cap.ROUND);
        fill.setStrokeCap(Paint.Cap.ROUND);
        setAccent(ArtColors.FALLBACK_ACCENT);
    }

    public void setAccent(int color) {
        fill.setColor(color);
        thumb.setColor(color);
        invalidate();
    }

    public void setOnSeekListener(OnSeekListener l) {
        listener = l;
    }

    public void setProgress(float fraction) {
        progress = clamp(fraction);
        if (!dragging) invalidate();
    }

    public boolean isDragging() {
        return dragging;
    }

    public float getDragFraction() {
        return dragFraction;
    }

    private float pad() {
        return 9 * dp;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float pad = pad();
        float w = getWidth() - pad * 2;
        float cy = getHeight() / 2f;
        float stroke = 4 * dp;
        track.setStrokeWidth(stroke);
        fill.setStrokeWidth(stroke);
        float frac = dragging ? dragFraction : progress;
        float x = pad + w * frac;
        canvas.drawLine(pad, cy, pad + w, cy, track);
        if (frac > 0) canvas.drawLine(pad, cy, x, cy, fill);
        if (isEnabled()) {
            canvas.drawCircle(x, cy, (dragging ? 9 : 6.5f) * dp, thumb);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;
        float pad = pad();
        float f = clamp((e.getX() - pad) / Math.max(1, getWidth() - pad * 2));
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                dragging = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                dragFraction = f;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                dragFraction = f;
                invalidate();
                return true;
            case MotionEvent.ACTION_UP:
                dragFraction = f;
                progress = f;
                dragging = false;
                if (listener != null) listener.onSeek(f);
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                invalidate();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    private static float clamp(float f) {
        return Math.max(0f, Math.min(1f, f));
    }
}
