package com.satyammishra.gridstudio.imaging;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

import com.satyammishra.gridstudio.model.GridSettings;

/**
 * Draws the cell grid, diagonal and radial guides and the margin numbers.
 *
 * <p>Numbers sit on translucent ruler strips over the top and left edges of
 * the artwork, centred on the cell they name. The editor keeps those strips
 * fixed to the visible screen edges while zooming and panning, so they behave
 * like a ruler. The strips are drawn after the grid, so the image remains
 * visible beneath them, and they keep a small fixed screen size so zooming
 * never lets the numbers cover the picture.
 */
public final class GridRenderer {

    private static final int INK = 0xFF16201E;
    /** Translucent white ruler strip: the photo stays visible underneath. */
    private static final int LABEL_BAND = 0xB8FFFFFF;

    private static final float VIEWPORT_BAND_DP = 13f;
    private static final float VIEWPORT_TEXT_DP = 7.5f;

    private GridRenderer() {
    }

    /**
     * Draws with the physical stroke width used by the saved and shared image.
     */
    public static void draw(Canvas canvas, PaperLayout layout, GridSettings s) {
        draw(canvas, layout, s, 0f);
    }

    /**
     * @param fixedStrokePx when greater than zero, grid lines use this exact
     *                      screen-pixel width instead of the physical width.
     *                      The editor passes a fixed width so lines stay thin
     *                      while the sheet is pinch-zoomed. Geometry, cell
     *                      measurements and the exported image are unchanged.
     */
    public static void draw(Canvas canvas, PaperLayout layout, GridSettings s,
                            float fixedStrokePx) {
        draw(canvas, layout, s, fixedStrokePx, true);
    }

    /**
     * @param withLabels when false the grid is drawn alone. The editor uses
     *                   this so it can place the labels in viewport-fixed
     *                   ruler strips with {@link #drawViewportRulers}.
     */
    public static void draw(Canvas canvas, PaperLayout layout, GridSettings s,
                            float fixedStrokePx, boolean withLabels) {
        if (layout == null || s == null) return;
        if (!s.showGrid && !s.diagonal && !s.radial && !s.labels) return;

        float left = layout.draw.left;
        float top = layout.draw.top;
        float w = layout.draw.width();
        float h = layout.draw.height();
        if (w < 4f || h < 4f) return;

        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setColor(s.color);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        if (fixedStrokePx > 0f) {
            line.setStrokeWidth(fixedStrokePx);
        } else {
            // Export stroke widths are physical: 1 pt = 0.3528 mm.
            line.setStrokeWidth(Math.max(1f, s.strokeDp * (25.4f / 72f) * layout.pxPerMm));
        }

        int save = canvas.save();
        canvas.clipRect(layout.draw);

        if (s.showGrid) {
            for (int i = 1; i < layout.cols; i++) {
                float x = left + i * layout.cellWidth;
                canvas.drawLine(x, top, x, top + h, line);
            }
            for (int j = 1; j < layout.rows; j++) {
                float y = top + j * layout.cellHeight;
                canvas.drawLine(left, y, left + w, y, line);
            }
            canvas.drawRect(left, top, left + w, top + h, line);
        }

        if (s.diagonal) {
            // One path for every cell keeps large sheets (A0) smooth.
            Path diagonals = new Path();
            for (int j = 0; j < layout.rows; j++) {
                for (int i = 0; i < layout.cols; i++) {
                    float x = left + i * layout.cellWidth;
                    float y = top + j * layout.cellHeight;
                    float right = x + layout.cellWidth;
                    float bottom = y + layout.cellHeight;
                    diagonals.moveTo(x, y);
                    diagonals.lineTo(right, bottom);
                    diagonals.moveTo(right, y);
                    diagonals.lineTo(x, bottom);
                }
            }
            canvas.drawPath(diagonals, line);
        }

        if (s.radial) {
            float cx = left + w / 2f;
            float cy = top + h / 2f;
            // Centre cross.
            canvas.drawLine(left, cy, left + w, cy, line);
            canvas.drawLine(cx, top, cx, top + h, line);
            // Rays to the four corners.
            canvas.drawLine(cx, cy, left, top, line);
            canvas.drawLine(cx, cy, left + w, top, line);
            canvas.drawLine(cx, cy, left, top + h, line);
            canvas.drawLine(cx, cy, left + w, top + h, line);
        }

        canvas.restoreToCount(save);

        if (withLabels && s.labels && layout.labelBand > 0f) {
            drawPaperLabels(canvas, layout);
        }
    }

    /**
     * Draws translucent rulers at the visible top and left edges of the
     * editor. Unlike the paper-edge strips used for export, these stay put
     * while the sheet is panned, and their labels follow the cells currently
     * under each ruler. The strip and text keep a fixed, small screen size so
     * zooming in does not turn them into a wide band over the artwork.
     */
    public static void drawViewportRulers(Canvas canvas, PaperLayout layout,
                                          GridSettings s, float viewWidth,
                                          float viewHeight, float density) {
        if (layout == null || s == null || !s.labels) return;
        if (layout.labelBand <= 0f || layout.cols < 1 || layout.rows < 1) return;
        if (viewWidth < 4f || viewHeight < 4f) return;

        float band = Math.min(VIEWPORT_BAND_DP * density,
                Math.min(viewWidth, viewHeight) * 0.24f);
        band = Math.min(band, 0.42f * Math.min(layout.cellWidth, layout.cellHeight));
        if (band < 2f) return;

        float left = Math.max(0f, layout.page.left);
        float top = Math.max(0f, layout.page.top);
        float right = Math.min(viewWidth, layout.page.right);
        float bottom = Math.min(viewHeight, layout.page.bottom);
        if (right - left < 8f || bottom - top < 8f) return;

        float topBand = Math.min(band, bottom - top);
        float leftBand = Math.min(band, right - left);

        Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bandPaint.setColor(LABEL_BAND);
        canvas.drawRect(left, top, right, top + topBand, bandPaint);
        canvas.drawRect(left, top + topBand, left + leftBand, bottom, bandPaint);

        float text = Math.min(VIEWPORT_TEXT_DP * density, topBand * 0.62f);
        text = Math.min(text, leftBand * 0.50f);
        if (text < 3f) return;

        Paint ink = labelPaint(text);

        float columnBaseline = top + topBand / 2f + text * 0.35f;
        for (int i = 0; i < layout.cols; i++) {
            float x = layout.draw.left + (i + 0.5f) * layout.cellWidth;
            if (x < left || x > right) continue;
            canvas.drawText(String.valueOf(i + 1), x, columnBaseline, ink);
        }

        float rowTop = top + topBand;
        float rowX = left + leftBand / 2f;
        for (int j = 0; j < layout.rows; j++) {
            float centerY = layout.draw.top + (j + 0.5f) * layout.cellHeight;
            if (centerY < rowTop || centerY > bottom) continue;
            canvas.drawText(String.valueOf(j + 1), rowX,
                    centerY + text * 0.35f, ink);
        }
    }

    private static Paint labelPaint(float text) {
        Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setColor(INK);
        ink.setTextSize(text);
        ink.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        ink.setTextAlign(Paint.Align.CENTER);
        return ink;
    }

    private static void drawPaperLabels(Canvas canvas, PaperLayout layout) {
        float band = layout.labelBand;
        float text = layout.labelPx;
        if (band < 2f) return;

        Paint bandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bandPaint.setColor(LABEL_BAND);

        // Draw the top strip full width, then the left strip below it. That
        // avoids a double-alpha square in the top-left corner.
        canvas.drawRect(layout.page.left, layout.page.top,
                layout.page.right, layout.page.top + band, bandPaint);
        canvas.drawRect(layout.page.left, layout.page.top + band,
                layout.page.left + band, layout.page.bottom, bandPaint);

        if (text < 4f) return;

        Paint ink = labelPaint(text);

        float columnBaseline = layout.page.top + band / 2f + text * 0.35f;
        for (int i = 0; i < layout.cols; i++) {
            float x = layout.draw.left + (i + 0.5f) * layout.cellWidth;
            canvas.drawText(String.valueOf(i + 1), x, columnBaseline, ink);
        }

        // The first row label would land in the top strip, so start below it.
        float rowTop = layout.page.top + band;
        float rowX = layout.page.left + band / 2f;
        for (int j = 0; j < layout.rows; j++) {
            float centerY = layout.draw.top + (j + 0.5f) * layout.cellHeight;
            if (centerY < rowTop) continue;
            float y = centerY + text * 0.35f;
            canvas.drawText(String.valueOf(j + 1), rowX, y, ink);
        }
    }
}
