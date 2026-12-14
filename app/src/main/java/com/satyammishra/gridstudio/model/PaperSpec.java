package com.satyammishra.gridstudio.model;

import java.util.Locale;

/**
 * A sheet of paper in real-world millimetres. ISO A sizes are exact by
 * definition; "Custom" lets the artist type any size they print at.
 *
 * <p>Everything downstream (cell count, label strips, export resolution)
 * derives from these millimetre values, so an A4 sheet with 15 mm cells is
 * always 14 x 20 cells — on a phone, on a tablet and in the exported PNG.
 */
public final class PaperSpec {

    public static final int CUSTOM = 6;
    public static final String[] NAMES = {"A5", "A4", "A3", "A2", "A1", "A0", "Custom"};

    /** Short edge x long edge in millimetres, portrait. */
    private static final float[][] ISO = {
            {148f, 210f},   // A5
            {210f, 297f},   // A4
            {297f, 420f},   // A3
            {420f, 594f},   // A2
            {594f, 841f},   // A1
            {841f, 1189f}   // A0
    };

    public static final float MIN_CUSTOM_MM = 50f;
    public static final float MAX_CUSTOM_MM = 1000f;

    public int size = 1;
    public boolean landscape = false;
    public float customWidthMm = 210f;
    public float customHeightMm = 297f;

    public float widthMm() {
        float w = baseWidth();
        float h = baseHeight();
        return landscape ? h : w;
    }

    public float heightMm() {
        float w = baseWidth();
        float h = baseHeight();
        return landscape ? w : h;
    }

    private float baseWidth() {
        return size >= 0 && size < ISO.length ? ISO[size][0] : clampedCustom(customWidthMm);
    }

    private float baseHeight() {
        return size >= 0 && size < ISO.length ? ISO[size][1] : clampedCustom(customHeightMm);
    }

    public String sizeName() {
        return NAMES[clampIndex(size)];
    }

    public String orientationName() {
        return landscape ? "landscape" : "portrait";
    }

    /** "A4 · 210 × 297 mm" for summaries. */
    public String dimensionLabel() {
        return String.format(Locale.US, "%s · %.0f × %.0f mm",
                sizeName(), widthMm(), heightMm());
    }

    public boolean isCustom() {
        return size == CUSTOM;
    }

    public PaperSpec copy() {
        PaperSpec p = new PaperSpec();
        p.set(this);
        return p;
    }

    public void set(PaperSpec other) {
        size = clampIndex(other.size);
        landscape = other.landscape;
        customWidthMm = clampedCustom(other.customWidthMm);
        customHeightMm = clampedCustom(other.customHeightMm);
    }

    public static int clampIndex(int index) {
        return index < 0 ? 0 : (index >= NAMES.length ? NAMES.length - 1 : index);
    }

    public static float clampedCustom(float mm) {
        if (Float.isNaN(mm) || mm < MIN_CUSTOM_MM) return MIN_CUSTOM_MM;
        return Math.min(MAX_CUSTOM_MM, mm);
    }
}
