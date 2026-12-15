package com.poopytom.lockdeck;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/** LCD-style segmented progress bar you can drag to scrub. */
public class SegmentBar extends View {

    public interface OnSeekListener {
        void onSeek(float fraction);
    }

    private final float dp;
    private final Paint on = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint off = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);

    private float progress;
    private boolean dragging;
    private float dragFraction;
    private OnSeekListener listener;

    public SegmentBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        on.setColor(0xFF1E2914);
        off.setColor(0x2A1E2914); // faint "ghost" segments, like a real LCD
        head.setColor(0xFF1E2914);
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

    private float shown() {
        return dragging ? dragFraction : progress;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float segW = 4 * dp;
        float gap = 2 * dp;
        int count = Math.max(1, (int) ((w + gap) / (segW + gap)));
        // spread leftover pixels so the bar is flush on both ends
        float used = count * segW + (count - 1) * gap;
        float extra = (w - used) / Math.max(1, count - 1);
        float barTop = h * 0.2f;
        float barBottom = h * 0.8f;
        float frac = shown();
        int filled = Math.round(frac * count);
        float x = 0;
        for (int i = 0; i < count; i++) {
            Paint p = i < filled ? on : off;
            canvas.drawRect(x, barTop, x + segW, barBottom, p);
            x += segW + gap + extra;
        }
        if (isEnabled()) {
            // playhead marker
            float hx = Math.min(w - segW, Math.max(0, frac * w - segW / 2));
            canvas.drawRect(hx, 0, hx + segW, h, head);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!isEnabled()) return false;
        float f = clamp(e.getX() / Math.max(1, getWidth()));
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
