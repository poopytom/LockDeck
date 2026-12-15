package com.poopytom.lockdeck;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** Full-screen background: blurred album art washed with the art's own color. */
public class BackdropView extends View {

    private Bitmap blurred;
    private int deep = ArtColors.deep(ArtColors.FALLBACK_ACCENT);

    private final Paint art = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint wash = new Paint();
    private final Rect src = new Rect();
    private final RectF dst = new RectF();

    public BackdropView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void set(Bitmap blurredArt, int accent) {
        blurred = blurredArt;
        deep = ArtColors.deep(accent);
        rebuildWash();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        rebuildWash();
    }

    private void rebuildWash() {
        int h = Math.max(1, getHeight());
        // light at the top so the art color shows, deep and dark at the bottom so text reads
        int top = (deep & 0x00FFFFFF) | 0x66000000;
        int bottom = 0xF0000000 | (darker(deep) & 0x00FFFFFF);
        wash.setShader(new LinearGradient(0, 0, 0, h, top, bottom, Shader.TileMode.CLAMP));
    }

    private static int darker(int c) {
        int r = ((c >> 16) & 0xFF) / 2;
        int g = ((c >> 8) & 0xFF) / 2;
        int b = (c & 0xFF) / 2;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        canvas.drawColor(deep);
        if (blurred != null && !blurred.isRecycled()) {
            // center-crop the square blur into the tall screen
            int bw = blurred.getWidth();
            int bh = blurred.getHeight();
            float viewRatio = w / (float) h;
            int cropW = Math.max(1, Math.round(bh * viewRatio));
            if (cropW > bw) cropW = bw;
            int left = (bw - cropW) / 2;
            src.set(left, 0, left + cropW, bh);
            dst.set(0, 0, w, h);
            canvas.drawBitmap(blurred, src, dst, art);
        }
        canvas.drawRect(0, 0, w, h, wash);
    }
}
