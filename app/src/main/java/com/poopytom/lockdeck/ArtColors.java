package com.poopytom.lockdeck;

import android.graphics.Bitmap;
import android.graphics.Color;

/** Pulls an accent color and a blurred backdrop out of album art (like Retro Music does). */
final class ArtColors {

    static final int FALLBACK_ACCENT = 0xFFFF6E6E;

    private ArtColors() {
    }

    /** The art's most prominent vivid color, tuned bright enough to read on a dark background. */
    static int accent(Bitmap art) {
        if (art == null || art.isRecycled()) return FALLBACK_ACCENT;
        final int n = 32;
        Bitmap small = Bitmap.createScaledBitmap(art, n, n, true);
        int[] px = new int[n * n];
        small.getPixels(px, 0, n, 0, 0, n, n);

        float[] weight = new float[36];
        float[] sumH = new float[36];
        float[] sumS = new float[36];
        float[] sumV = new float[36];
        float[] hsv = new float[3];
        float total = 0;
        for (int c : px) {
            Color.colorToHSV(c, hsv);
            if (hsv[2] < 0.15f) continue; // ignore near-black
            float score = hsv[1] * hsv[1] * hsv[2];
            int b = Math.min(35, (int) (hsv[0] / 10f));
            weight[b] += score;
            sumH[b] += hsv[0] * score;
            sumS[b] += hsv[1] * score;
            sumV[b] += hsv[2] * score;
            total += score;
        }
        if (total < 3f) {
            // mostly grey/black/white art: use a soft neutral
            return 0xFFD8D8D8;
        }
        int best = 0;
        for (int i = 1; i < 36; i++) if (weight[i] > weight[best]) best = i;
        float w = weight[best];
        float h = sumH[best] / w;
        float s = clamp(sumS[best] / w, 0.45f, 0.85f);
        float v = clamp(sumV[best] / w, 0.80f, 0.98f);
        return Color.HSVToColor(new float[]{h, s, v});
    }

    /** A deep, dark version of the accent for the background. */
    static int deep(int accent) {
        float[] hsv = new float[3];
        Color.colorToHSV(accent, hsv);
        hsv[1] = hsv[1] * 0.7f;
        hsv[2] = 0.22f;
        return Color.HSVToColor(hsv);
    }

    /** Black or white, whichever reads better on the given color. */
    static int onColor(int c) {
        double lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
        return lum > 0.62 ? 0xFF1A1A1A : Color.WHITE;
    }

    /** A tiny, heavily blurred copy of the art; drawn stretched it becomes a soft backdrop. */
    static Bitmap blur(Bitmap art) {
        if (art == null || art.isRecycled()) return null;
        final int n = 24;
        Bitmap small = Bitmap.createScaledBitmap(art, n, n, true).copy(Bitmap.Config.ARGB_8888, true);
        int[] px = new int[n * n];
        small.getPixels(px, 0, n, 0, 0, n, n);
        for (int pass = 0; pass < 3; pass++) px = boxBlur(px, n, 2);
        small.setPixels(px, 0, n, 0, 0, n, n);
        return small;
    }

    private static int[] boxBlur(int[] in, int n, int r) {
        int[] out = new int[in.length];
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int rs = 0, gs = 0, bs = 0, count = 0;
                for (int dy = -r; dy <= r; dy++) {
                    int yy = Math.max(0, Math.min(n - 1, y + dy));
                    for (int dx = -r; dx <= r; dx++) {
                        int xx = Math.max(0, Math.min(n - 1, x + dx));
                        int c = in[yy * n + xx];
                        rs += (c >> 16) & 0xFF;
                        gs += (c >> 8) & 0xFF;
                        bs += c & 0xFF;
                        count++;
                    }
                }
                out[y * n + x] = 0xFF000000 | ((rs / count) << 16) | ((gs / count) << 8) | (bs / count);
            }
        }
        return out;
    }

    private static float clamp(float f, float lo, float hi) {
        return Math.max(lo, Math.min(hi, f));
    }
}
