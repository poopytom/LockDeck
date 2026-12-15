package com.poopytom.lockdeck;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** Square album art in a dark bezel, with CRT-style scanlines and a glass glare. */
public class ArtView extends View {

    private final float dp;
    private Bitmap art;

    private final Paint bezel = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint scan = new Paint();
    private final Paint glare = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint groove = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final RectF outer = new RectF();
    private final RectF inner = new RectF();
    private final Rect src = new Rect();

    public ArtView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        bezel.setColor(0xFF0E0D0C);
        scan.setColor(Color.BLACK);
        scan.setAlpha(38);
        groove.setStyle(Paint.Style.STROKE);
        groove.setStrokeWidth(Math.max(1f, dp * 0.6f));
        groove.setColor(0x22FFFFFF);
        label.setColor(0xFFB5C592);
    }

    public void setArt(Bitmap bitmap) {
        art = bitmap;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int size = Math.min(w, h);
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        float radius = 10 * dp;
        float pad = 4 * dp;
        outer.set(0, 0, w, h);
        inner.set(pad, pad, w - pad, h - pad);
        clip.reset();
        clip.addRoundRect(inner, radius - pad / 2, radius - pad / 2, Path.Direction.CW);
        glare.setShader(new LinearGradient(0, 0, w * 0.6f, h * 0.6f,
                0x30FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        disc.setShader(new RadialGradient(w / 2f, h / 2f, w / 2f,
                new int[]{0xFF2A2724, 0xFF141312, 0xFF0A0A0A},
                new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float radius = 10 * dp;
        canvas.drawRoundRect(outer, radius, radius, bezel);

        canvas.save();
        canvas.clipPath(clip);

        if (art != null && !art.isRecycled()) {
            // center-crop the art into the square window
            int bw = art.getWidth();
            int bh = art.getHeight();
            int side = Math.min(bw, bh);
            int left = (bw - side) / 2;
            int top = (bh - side) / 2;
            src.set(left, top, left + side, top + side);
            canvas.drawBitmap(art, src, inner, bitmapPaint);
        } else {
            drawRecord(canvas);
        }

        // scanlines
        float step = Math.max(3f, 2.5f * dp);
        float lineH = Math.max(1f, step / 3f);
        for (float y = inner.top; y < inner.bottom; y += step) {
            canvas.drawRect(inner.left, y, inner.right, y + lineH, scan);
        }

        // glass glare
        canvas.drawRect(inner, glare);
        canvas.restore();
    }

    /** Placeholder when the music app provides no art: a vinyl record. */
    private void drawRecord(Canvas canvas) {
        canvas.drawColor(0xFF1C1A18);
        float cx = inner.centerX();
        float cy = inner.centerY();
        float r = inner.width() * 0.42f;
        canvas.drawCircle(cx, cy, r, disc);
        for (float g = r * 0.45f; g < r; g += r * 0.07f) {
            canvas.drawCircle(cx, cy, g, groove);
        }
        canvas.drawCircle(cx, cy, r * 0.3f, label);
        Paint hole = new Paint(Paint.ANTI_ALIAS_FLAG);
        hole.setColor(0xFF1C1A18);
        canvas.drawCircle(cx, cy, r * 0.05f, hole);
    }
}
