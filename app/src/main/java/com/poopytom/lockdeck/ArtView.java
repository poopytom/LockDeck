package com.poopytom.lockdeck;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewOutlineProvider;

/** Big square album-art card with rounded corners and a drop shadow. */
public class ArtView extends View {

    private final float dp;
    private final float radius;
    private Bitmap art;
    private int accent = ArtColors.FALLBACK_ACCENT;

    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint groove = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hole = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clip = new Path();
    private final RectF bounds = new RectF();
    private final Rect src = new Rect();

    public ArtView(Context context, AttributeSet attrs) {
        super(context, attrs);
        dp = getResources().getDisplayMetrics().density;
        radius = 12 * dp;
        groove.setStyle(Paint.Style.STROKE);
        groove.setStrokeWidth(Math.max(1f, dp * 0.6f));
        groove.setColor(0x22FFFFFF);
        hole.setColor(0xFF111111);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        setClipToOutline(true);
        setElevation(10 * dp);
    }

    public void setArt(Bitmap bitmap, int accentColor) {
        art = bitmap;
        accent = accentColor;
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
        bounds.set(0, 0, w, h);
        clip.reset();
        clip.addRoundRect(bounds, radius, radius, Path.Direction.CW);
        disc.setShader(new RadialGradient(w / 2f, h / 2f, w / 2f,
                new int[]{0xFF2A2A2A, 0xFF151515, 0xFF0A0A0A},
                new float[]{0f, 0.7f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.save();
        canvas.clipPath(clip);
        if (art != null && !art.isRecycled()) {
            int bw = art.getWidth();
            int bh = art.getHeight();
            int side = Math.min(bw, bh);
            int left = (bw - side) / 2;
            int top = (bh - side) / 2;
            src.set(left, top, left + side, top + side);
            canvas.drawBitmap(art, src, bounds, bitmapPaint);
        } else {
            drawRecord(canvas);
        }
        canvas.restore();
    }

    /** Placeholder when the music app gives no art: a vinyl record with a colored label. */
    private void drawRecord(Canvas canvas) {
        canvas.drawColor(ArtColors.deep(accent));
        float cx = bounds.centerX();
        float cy = bounds.centerY();
        float r = bounds.width() * 0.4f;
        canvas.drawCircle(cx, cy, r, disc);
        for (float g = r * 0.45f; g < r; g += r * 0.07f) {
            canvas.drawCircle(cx, cy, g, groove);
        }
        label.setColor(accent);
        canvas.drawCircle(cx, cy, r * 0.3f, label);
        canvas.drawCircle(cx, cy, r * 0.05f, hole);
    }
}
