package com.satyammishra.gridstudio.imaging;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;

import com.satyammishra.gridstudio.model.GridSettings;

/**
 * Geometry of one printed sheet: the paper rectangle, the full-bleed drawing
 * area, the cell grid and the pixel-per-millimetre scale.
 *
 * <p>The same object feeds the on-screen canvas and the PNG export, so the
 * generated cell positions and label positions are identical everywhere.
 */
public final class PaperLayout {

    public final RectF page = new RectF();
    /** Full paper area. The photo and grid run edge to edge. */
    public final RectF draw = new RectF();

    public float pxPerMm;
    /** Thickness of the translucent ruler strip drawn over the top/left edge. */
    public float labelBand;
    public float labelPx;
    public int cols;
    public int rows;
    public float cellWidth;
    public float cellHeight;

    private PaperLayout() {
    }

    /**
     * @param left      paper left edge in the target coordinate space
     * @param top       paper top edge
     * @param widthPx   paper width in pixels
     * @param heightPx  paper height in pixels (must match the paper aspect)
     */
    public static PaperLayout compute(GridSettings s, float left, float top,
                                      float widthPx, float heightPx) {
        PaperLayout layout = new PaperLayout();
        layout.page.set(left, top, left + widthPx, top + heightPx);
        layout.pxPerMm = widthPx / Math.max(1f, s.paper.widthMm());
        layout.cols = s.columns();
        layout.rows = s.rows();

        // The paper is full-bleed: the photo and grid extend under the
        // translucent number strips instead of being inset by a gutter.
        layout.draw.set(layout.page);
        layout.cellWidth = layout.draw.width() / layout.cols;
        layout.cellHeight = layout.draw.height() / layout.rows;

        float bandMm = 0f;
        if (s.labels) {
            bandMm = clamp(7f, 16f, s.cellWidthMm() * 0.34f + 4f);
        }
        layout.labelBand = Math.min(bandMm * layout.pxPerMm,
                0.42f * Math.min(layout.cellWidth, layout.cellHeight));

        float cell = Math.min(layout.cellWidth, layout.cellHeight);
        layout.labelPx = Math.max(0f,
                Math.min(cell * 0.34f, layout.labelBand * 0.50f));
        return layout;
    }

    /**
     * Width-to-height ratio of the drawing area for the current settings.
     *
     * <p>The photo crop step uses this so the portion the artist chooses maps
     * onto the sheet without being cropped a second time.
     */
    public static float drawAspect(GridSettings s) {
        if (s == null) return 1f;
        return Math.max(1f, s.paper.widthMm())
                / Math.max(1f, s.paper.heightMm());
    }

    /** Draws the photo centre-cropped to fill the drawing area. */
    public void drawPhoto(Canvas canvas, Bitmap bitmap, Paint paint) {
        if (bitmap == null || draw.width() < 1f || draw.height() < 1f) return;
        float scale = Math.max(draw.width() / bitmap.getWidth(),
                draw.height() / bitmap.getHeight());
        float dx = draw.centerX() - bitmap.getWidth() * scale / 2f;
        float dy = draw.centerY() - bitmap.getHeight() * scale / 2f;

        int save = canvas.save();
        canvas.clipRect(draw);
        canvas.drawBitmap(bitmap, null, new RectF(dx, dy, dx + bitmap.getWidth() * scale,
                dy + bitmap.getHeight() * scale), paint);
        canvas.restoreToCount(save);
    }

    /** Maps bitmap pixels to screen/export pixels for the centre-cropped photo. */
    public void photoMatrix(Matrix out, Bitmap bitmap) {
        out.reset();
        if (bitmap == null) return;
        float scale = Math.max(draw.width() / bitmap.getWidth(),
                draw.height() / bitmap.getHeight());
        out.setScale(scale, scale);
        out.postTranslate(
                draw.centerX() - bitmap.getWidth() * scale / 2f,
                draw.centerY() - bitmap.getHeight() * scale / 2f);
    }

    private static float clamp(float min, float max, float value) {
        return value < min ? min : (value > max ? max : value);
    }
}
