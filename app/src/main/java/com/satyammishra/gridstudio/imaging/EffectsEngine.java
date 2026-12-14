package com.satyammishra.gridstudio.imaging;

import android.graphics.Bitmap;

/**
 * A small, dependency-free image processing pipeline. Every effect is a pure
 * pixel transformation, so results are deterministic and identical on every
 * device. Strength blends the effect with the untouched source.
 */
public final class EffectsEngine {

    public static final int COUNT = 12;

    public static final int ORIGINAL = 0;
    public static final int MONO = 1;
    public static final int SEPIA = 2;
    public static final int INVERT = 3;
    public static final int WARM = 4;
    public static final int COOL = 5;
    public static final int VINTAGE = 6;
    public static final int PUNCH = 7;
    public static final int FADE = 8;
    public static final int POSTERIZE = 9;
    public static final int SKETCH = 10;
    public static final int VIGNETTE = 11;

    private EffectsEngine() {
    }

    /**
     * Returns the processed bitmap, or {@code src} itself when no work is
     * needed (index 0 or strength 0). Callers must not recycle the source
     * when the returned instance is identical.
     */
    public static Bitmap apply(Bitmap src, int index, int strengthPercent) {
        if (src == null) return null;
        int strength = Math.max(0, Math.min(100, strengthPercent));
        if (index <= 0 || strength == 0) return src;

        int w = src.getWidth();
        int h = src.getHeight();
        int n = w * h;
        int[] in = new int[n];
        int[] out = new int[n];
        src.getPixels(in, 0, w, 0, 0, w, h);

        process(in, out, w, h, index);
        if (strength < 100) {
            blend(in, out, strength);
        }

        Bitmap result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        result.setPixels(out, 0, w, 0, 0, w, h);
        return result;
    }

    private static void process(int[] in, int[] out, int w, int h, int index) {
        switch (index) {
            case MONO:
                mono(in, out);
                break;
            case SEPIA:
                sepia(in, out);
                break;
            case INVERT:
                invert(in, out);
                break;
            case WARM:
                warm(in, out);
                break;
            case COOL:
                cool(in, out);
                break;
            case VINTAGE:
                vintage(in, out);
                break;
            case PUNCH:
                punch(in, out);
                break;
            case FADE:
                fade(in, out);
                break;
            case POSTERIZE:
                posterize(in, out);
                break;
            case SKETCH:
                sketch(in, out, w, h);
                break;
            case VIGNETTE:
                vignette(in, out, w, h);
                break;
            default:
                System.arraycopy(in, 0, out, 0, in.length);
                break;
        }
    }

    private static void mono(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int v = luminance(in[i]);
            out[i] = (in[i] & 0xFF000000) | (v << 16) | (v << 8) | v;
        }
    }

    private static void sepia(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = (c >> 16) & 0xFF;
            int g = (c >> 8) & 0xFF;
            int b = c & 0xFF;
            int nr = clamp((int) (0.393f * r + 0.769f * g + 0.189f * b));
            int ng = clamp((int) (0.349f * r + 0.686f * g + 0.168f * b));
            int nb = clamp((int) (0.272f * r + 0.534f * g + 0.131f * b));
            out[i] = (c & 0xFF000000) | (nr << 16) | (ng << 8) | nb;
        }
    }

    private static void invert(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = 255 - ((c >> 16) & 0xFF);
            int g = 255 - ((c >> 8) & 0xFF);
            int b = 255 - (c & 0xFF);
            out[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static void warm(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = clamp(((c >> 16) & 0xFF) + 20);
            int g = clamp(((c >> 8) & 0xFF) + 6);
            int b = clamp((c & 0xFF) - 16);
            out[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static void cool(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = clamp(((c >> 16) & 0xFF) - 18);
            int g = clamp(((c >> 8) & 0xFF) + 4);
            int b = clamp((c & 0xFF) + 22);
            out[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static void vintage(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = (c >> 16) & 0xFF;
            int g = (c >> 8) & 0xFF;
            int b = c & 0xFF;
            int sr = clamp((int) (0.393f * r + 0.769f * g + 0.189f * b));
            int sg = clamp((int) (0.349f * r + 0.686f * g + 0.168f * b));
            int sb = clamp((int) (0.272f * r + 0.534f * g + 0.131f * b));
            // Lift the shadows and compress the highlights for an aged print.
            sr = clamp((int) (28 + sr * 0.80f));
            sg = clamp((int) (22 + sg * 0.78f));
            sb = clamp((int) (16 + sb * 0.74f));
            out[i] = (c & 0xFF000000) | (sr << 16) | (sg << 8) | sb;
        }
    }

    private static void punch(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = (c >> 16) & 0xFF;
            int g = (c >> 8) & 0xFF;
            int b = c & 0xFF;
            int l = luminance(c);
            // Saturation boost around the pixel's own luminance.
            r = clamp(l + (int) ((r - l) * 1.35f));
            g = clamp(l + (int) ((g - l) * 1.35f));
            b = clamp(l + (int) ((b - l) * 1.35f));
            // Contrast curve.
            r = clamp((int) ((r - 128) * 1.18f + 128));
            g = clamp((int) ((g - 128) * 1.18f + 128));
            b = clamp((int) ((b - 128) * 1.18f + 128));
            out[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static void fade(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = clamp((int) (26 + ((c >> 16) & 0xFF) * 0.80f));
            int g = clamp((int) (24 + ((c >> 8) & 0xFF) * 0.80f));
            int b = clamp((int) (30 + (c & 0xFF) * 0.80f));
            out[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static void posterize(int[] in, int[] out) {
        for (int i = 0; i < in.length; i++) {
            int c = in[i];
            int r = quantize((c >> 16) & 0xFF);
            int g = quantize((c >> 8) & 0xFF);
            int b = quantize(c & 0xFF);
            out[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static void sketch(int[] in, int[] out, int w, int h) {
        int[] gray = new int[in.length];
        for (int i = 0; i < in.length; i++) {
            gray[i] = luminance(in[i]);
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                int gx = 0;
                int gy = 0;
                if (x > 0 && x < w - 1 && y > 0 && y < h - 1) {
                    int tl = gray[i - w - 1];
                    int tc = gray[i - w];
                    int tr = gray[i - w + 1];
                    int ml = gray[i - 1];
                    int mr = gray[i + 1];
                    int bl = gray[i + w - 1];
                    int bc = gray[i + w];
                    int br = gray[i + w + 1];
                    gx = -tl - 2 * ml - bl + tr + 2 * mr + br;
                    gy = -tl - 2 * tc - tr + bl + 2 * bc + br;
                }
                int magnitude = (int) Math.sqrt(gx * gx + gy * gy);
                int v = 255 - Math.min(255, magnitude);
                // Push mid-tones to white so the result looks like pencil on paper.
                v = v < 64 ? 0 : clamp((v - 64) * 255 / 191);
                out[i] = (in[i] & 0xFF000000) | (v << 16) | (v << 8) | v;
            }
        }
    }

    private static void vignette(int[] in, int[] out, int w, int h) {
        float cx = w / 2f;
        float cy = h / 2f;
        float max = (float) Math.sqrt(cx * cx + cy * cy);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                float dx = (x - cx) / max;
                float dy = (y - cy) / max;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                float f = 1f - 0.80f * Math.max(0f, (d - 0.30f) / 0.70f);
                if (f < 0.18f) f = 0.18f;
                int c = in[i];
                int r = clamp((int) (((c >> 16) & 0xFF) * f));
                int g = clamp((int) (((c >> 8) & 0xFF) * f));
                int b = clamp((int) ((c & 0xFF) * f));
                out[i] = (c & 0xFF000000) | (r << 16) | (g << 8) | b;
            }
        }
    }

    private static void blend(int[] original, int[] processed, int strength) {
        int inv = 100 - strength;
        for (int i = 0; i < original.length; i++) {
            int o = original[i];
            int p = processed[i];
            int r = (((o >> 16) & 0xFF) * inv + ((p >> 16) & 0xFF) * strength) / 100;
            int g = (((o >> 8) & 0xFF) * inv + ((p >> 8) & 0xFF) * strength) / 100;
            int b = ((o & 0xFF) * inv + (p & 0xFF) * strength) / 100;
            processed[i] = (o & 0xFF000000) | (r << 16) | (g << 8) | b;
        }
    }

    private static int quantize(int v) {
        // Four evenly spaced levels per channel, centred in each band.
        int levels = 4;
        int step = 256 / levels;
        int q = (v / step) * step + step / 2;
        return clamp(q);
    }

    private static int luminance(int c) {
        return (299 * ((c >> 16) & 0xFF) + 587 * ((c >> 8) & 0xFF) + 114 * (c & 0xFF)) / 1000;
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }
}
