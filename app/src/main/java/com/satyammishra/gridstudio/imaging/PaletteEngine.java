package com.satyammishra.gridstudio.imaging;

import android.graphics.Bitmap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Deterministic k-means colour extraction. Runs on a small downscaled copy so
 * it is fast even on large photos, and returns each colour with the share of
 * pixels it represents.
 */
public final class PaletteEngine {

    public static final class Swatch {
        public final int color;
        public final float fraction;

        Swatch(int color, float fraction) {
            this.color = color;
            this.fraction = fraction;
        }
    }

    private PaletteEngine() {
    }

    public static List<Swatch> extract(Bitmap bitmap, int count) {
        List<Swatch> result = new ArrayList<>();
        if (bitmap == null || count <= 0) return result;

        int sampleWidth = Math.min(96, bitmap.getWidth());
        int sampleHeight = Math.max(1,
                Math.round(sampleWidth * bitmap.getHeight() / (float) bitmap.getWidth()));
        Bitmap small = Bitmap.createScaledBitmap(bitmap, sampleWidth, sampleHeight, true);
        int[] pixels = new int[sampleWidth * sampleHeight];
        small.getPixels(pixels, 0, sampleWidth, 0, 0, sampleWidth, sampleHeight);
        if (small != bitmap) small.recycle();

        int[] data = new int[pixels.length];
        int n = 0;
        for (int p : pixels) {
            if (((p >>> 24) & 0xFF) > 16) {
                data[n++] = p & 0xFFFFFF;
            }
        }
        if (n == 0) {
            result.add(new Swatch(0xFFFFFF, 1f));
            return result;
        }

        // Sort by luminance so the initial centroids span shadows to highlights.
        long[] keyed = new long[n];
        for (int i = 0; i < n; i++) {
            int rgb = data[i];
            int r = (rgb >> 16) & 0xFF;
            int g = (rgb >> 8) & 0xFF;
            int b = rgb & 0xFF;
            int lum = (299 * r + 587 * g + 114 * b) / 1000;
            keyed[i] = ((long) lum << 24) | rgb;
        }
        Arrays.sort(keyed);

        int k = Math.min(count, n);
        int[] centroids = new int[k];
        for (int i = 0; i < k; i++) {
            int index = (int) (((i + 0.5f) / k) * n);
            if (index >= n) index = n - 1;
            centroids[i] = (int) (keyed[index] & 0xFFFFFF);
        }

        int[] assignment = new int[n];
        long[] sumR = new long[k];
        long[] sumG = new long[k];
        long[] sumB = new long[k];
        int[] counts = new int[k];

        for (int iteration = 0; iteration < 10; iteration++) {
            Arrays.fill(sumR, 0);
            Arrays.fill(sumG, 0);
            Arrays.fill(sumB, 0);
            Arrays.fill(counts, 0);

            for (int i = 0; i < n; i++) {
                int rgb = (int) (keyed[i] & 0xFFFFFF);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                int best = 0;
                int bestDistance = Integer.MAX_VALUE;
                for (int c = 0; c < k; c++) {
                    int cr = (centroids[c] >> 16) & 0xFF;
                    int cg = (centroids[c] >> 8) & 0xFF;
                    int cb = centroids[c] & 0xFF;
                    int dr = r - cr;
                    int dg = g - cg;
                    int db = b - cb;
                    int distance = dr * dr + dg * dg + db * db;
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = c;
                    }
                }
                assignment[i] = best;
                sumR[best] += r;
                sumG[best] += g;
                sumB[best] += b;
                counts[best]++;
            }

            for (int c = 0; c < k; c++) {
                if (counts[c] > 0) {
                    int r = (int) (sumR[c] / counts[c]);
                    int g = (int) (sumG[c] / counts[c]);
                    int b = (int) (sumB[c] / counts[c]);
                    centroids[c] = (r << 16) | (g << 8) | b;
                }
            }
        }

        // Final population per cluster, then order from most to least used.
        int[] finalCounts = new int[k];
        for (int i = 0; i < n; i++) {
            finalCounts[assignment[i]]++;
        }
        Integer[] order = new Integer[k];
        for (int i = 0; i < k; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> Integer.compare(finalCounts[b], finalCounts[a]));

        for (int index : order) {
            if (finalCounts[index] == 0) continue;
            result.add(new Swatch(0xFF000000 | centroids[index],
                    finalCounts[index] / (float) n));
        }
        return result;
    }
}
