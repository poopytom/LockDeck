package com.poopytom.lockdeck;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * Transport button. "Filled" = the big round play/pause button in the art's color;
 * otherwise a plain white icon (back / next), like Retro Music's player.
 */
public class RetroButton extends View {

    public static final int ICON_PREV = 0;
    public static final int ICON_PLAY = 1;
    public static final int ICON_PAUSE = 2;
    public static final int ICON_NEXT = 3;

    private final float dp;
    private int icon = ICON_PLAY;
    private boolean filled;
    private int accent = ArtColors.FALLBACK_ACCENT;

    private final Paint circle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint press = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public RetroButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        setClickable(true);
        // keypad keys are handled by the screen itself, not by moving focus between buttons
        setFocusable(false);
        press.setColor(0x26FFFFFF);
    }

    public void setIcon(int newIcon) {
        if (icon != newIcon) {
            icon = newIcon;
            invalidate();
        }
    }

    public void setFilled(boolean f) {
        filled = f;
        invalidate();
    }

    public void setAccent(int color) {
        accent = color;
        invalidate();
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float r = Math.min(getWidth(), getHeight()) / 2f - 2 * dp;
        boolean pressed = isPressed();
        float s;
        if (filled) {
            circle.setColor(pressed ? shade(accent) : accent);
            canvas.drawCircle(cx, cy, r, circle);
            ink.setColor(ArtColors.onColor(accent));
            s = r * 0.36f;
        } else {
            if (pressed) canvas.drawCircle(cx, cy, r * 0.9f, press);
            ink.setColor(Color.WHITE);
            s = r * 0.36f;
        }
        drawIcon(canvas, cx, cy, s);
    }

    private static int shade(int c) {
        float[] hsv = new float[3];
        Color.colorToHSV(c, hsv);
        hsv[2] *= 0.8f;
        return Color.HSVToColor(hsv);
    }

    private void drawIcon(Canvas c, float cx, float cy, float s) {
        path.reset();
        switch (icon) {
            case ICON_PLAY:
                path.moveTo(cx - s * 0.7f, cy - s);
                path.lineTo(cx + s, cy);
                path.lineTo(cx - s * 0.7f, cy + s);
                path.close();
                c.drawPath(path, ink);
                break;
            case ICON_PAUSE:
                c.drawRect(cx - s * 0.75f, cy - s, cx - s * 0.22f, cy + s, ink);
                c.drawRect(cx + s * 0.22f, cy - s, cx + s * 0.75f, cy + s, ink);
                break;
            case ICON_PREV:
                c.drawRect(cx - s * 1.0f, cy - s * 0.85f, cx - s * 0.72f, cy + s * 0.85f, ink);
                path.moveTo(cx + s, cy - s * 0.85f);
                path.lineTo(cx - s * 0.72f, cy);
                path.lineTo(cx + s, cy + s * 0.85f);
                path.close();
                c.drawPath(path, ink);
                break;
            case ICON_NEXT:
                path.moveTo(cx - s, cy - s * 0.85f);
                path.lineTo(cx + s * 0.72f, cy);
                path.lineTo(cx - s, cy + s * 0.85f);
                path.close();
                c.drawPath(path, ink);
                c.drawRect(cx + s * 0.72f, cy - s * 0.85f, cx + s * 1.0f, cy + s * 0.85f, ink);
                break;
            default:
                break;
        }
    }
}
