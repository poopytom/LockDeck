package com.poopytom.lockdeck;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** Chunky beveled silver button with a drawn transport icon. */
public class RetroButton extends View {

    public static final int ICON_PREV = 0;
    public static final int ICON_PLAY = 1;
    public static final int ICON_PAUSE = 2;
    public static final int ICON_NEXT = 3;

    private final float dp;
    private int icon = ICON_PLAY;

    private final Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint face = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rim = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final Path path = new Path();

    private LinearGradient up;
    private LinearGradient down;

    public RetroButton(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        setClickable(true);
        setFocusable(true);
        shadow.setColor(0xFF0B0A09);
        rim.setStyle(Paint.Style.STROKE);
        rim.setStrokeWidth(1.2f * dp);
        rim.setColor(0xFF4A4741);
        shine.setStyle(Paint.Style.STROKE);
        shine.setStrokeWidth(1.2f * dp);
        shine.setColor(0x99FFFFFF);
        ink.setColor(0xFF2A2724);
    }

    public void setIcon(int newIcon) {
        if (icon != newIcon) {
            icon = newIcon;
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        up = new LinearGradient(0, 0, 0, h, 0xFFEDEBE6, 0xFF9C988F, Shader.TileMode.CLAMP);
        down = new LinearGradient(0, 0, 0, h, 0xFF8E8A82, 0xFFCFCBC3, Shader.TileMode.CLAMP);
    }

    @Override
    protected void drawableStateChanged() {
        super.drawableStateChanged();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float radius = 9 * dp;
        float depth = 3 * dp;
        boolean pressed = isPressed();
        float shift = pressed ? depth * 0.7f : 0f;

        // base shadow (the "hole" the button sits in)
        r.set(0, depth, w, h);
        canvas.drawRoundRect(r, radius, radius, shadow);

        // face
        r.set(0, shift, w, h - depth + shift);
        face.setShader(pressed ? down : up);
        canvas.drawRoundRect(r, radius, radius, face);
        canvas.drawRoundRect(r, radius, radius, rim);
        if (!pressed) {
            canvas.drawLine(r.left + radius, r.top + 1.5f * dp, r.right - radius, r.top + 1.5f * dp, shine);
        }

        // icon
        float cx = r.centerX();
        float cy = r.centerY();
        float s = Math.min(r.width(), r.height()) * 0.2f;
        drawIcon(canvas, cx, cy, s);
    }

    private void drawIcon(Canvas c, float cx, float cy, float s) {
        path.reset();
        switch (icon) {
            case ICON_PLAY:
                path.moveTo(cx - s * 0.75f, cy - s);
                path.lineTo(cx + s, cy);
                path.lineTo(cx - s * 0.75f, cy + s);
                path.close();
                c.drawPath(path, ink);
                break;
            case ICON_PAUSE:
                c.drawRect(cx - s * 0.8f, cy - s, cx - s * 0.25f, cy + s, ink);
                c.drawRect(cx + s * 0.25f, cy - s, cx + s * 0.8f, cy + s, ink);
                break;
            case ICON_PREV:
                c.drawRect(cx - s * 1.2f, cy - s * 0.8f, cx - s * 0.95f, cy + s * 0.8f, ink);
                triangle(c, cx - s * 0.95f, cy, s * 0.95f, s * 0.8f, false);
                triangle(c, cx, cy, s * 0.95f, s * 0.8f, false);
                break;
            case ICON_NEXT:
                triangle(c, cx - s * 0.95f, cy, s * 0.95f, s * 0.8f, true);
                triangle(c, cx, cy, s * 0.95f, s * 0.8f, true);
                c.drawRect(cx + s * 0.95f, cy - s * 0.8f, cx + s * 1.2f, cy + s * 0.8f, ink);
                break;
            default:
                break;
        }
    }

    /** Triangle occupying [x, x+w], pointing right or left. */
    private void triangle(Canvas c, float x, float cy, float w, float halfH, boolean right) {
        path.reset();
        if (right) {
            path.moveTo(x, cy - halfH);
            path.lineTo(x + w, cy);
            path.lineTo(x, cy + halfH);
        } else {
            path.moveTo(x + w, cy - halfH);
            path.lineTo(x, cy);
            path.lineTo(x + w, cy + halfH);
        }
        path.close();
        c.drawPath(path, ink);
    }
}
