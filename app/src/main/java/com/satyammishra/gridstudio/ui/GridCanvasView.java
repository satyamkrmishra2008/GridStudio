package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.Nullable;

import com.satyammishra.gridstudio.imaging.GridRenderer;
import com.satyammishra.gridstudio.imaging.PaperLayout;
import com.satyammishra.gridstudio.model.GridSettings;

/**
 * Shows the chosen sheet of paper with a full-bleed photo, the grid on top and
 * translucent number rulers pinned to the visible top and left edges.
 *
 * <p>Supports pinch-zoom, pan and double-tap-to-reset, plus an eyedropper that
 * maps a screen tap back through the crop to the exact source pixel.
 */
public class GridCanvasView extends View {

    public interface OnColorPickedListener {
        void onColorPicked(int color);
    }

    private static final float MAX_ZOOM = 8f;
    private static final float PAPER_PADDING_DP = 12f;

    private Bitmap bitmap;
    private GridSettings grid = new GridSettings();

    private final Matrix photoMatrix = new Matrix();
    private final Matrix inverse = new Matrix();
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint paperPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    @Nullable
    private PaperLayout layout;

    private float userScale = 1f;
    private float translateX = 0f;
    private float translateY = 0f;

    private boolean pickMode = false;
    private OnColorPickedListener colorListener;

    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;

    public GridCanvasView(Context context) {
        this(context, null);
    }

    public GridCanvasView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GridCanvasView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setFocusable(true);
        setClickable(true);

        paperPaint.setColor(0xFFFFFFFF);
        edgePaint.setStyle(Paint.Style.STROKE);
        edgePaint.setStrokeWidth(1f);
        edgePaint.setColor(0x33000000);

        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        float target = clamp(userScale * detector.getScaleFactor(), 1f, MAX_ZOOM);
                        zoomAround(target, detector.getFocusX(), detector.getFocusY());
                        return true;
                    }
                });

        gestureDetector = new GestureDetector(context,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDown(MotionEvent e) {
                        return true;
                    }

                    @Override
                    public boolean onScroll(@Nullable MotionEvent e1, MotionEvent e2,
                                            float distanceX, float distanceY) {
                        if (getWidth() == 0) return false;
                        translateX -= distanceX;
                        translateY -= distanceY;
                        clampPan();
                        invalidate();
                        return true;
                    }

                    @Override
                    public boolean onSingleTapUp(MotionEvent e) {
                        if (pickMode && bitmap != null) {
                            sampleAt(e.getX(), e.getY());
                            return true;
                        }
                        return false;
                    }

                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        resetView();
                        return true;
                    }
                });
    }

    public void setBitmap(@Nullable Bitmap bitmap) {
        if (this.bitmap == bitmap) return;
        boolean sameSize = this.bitmap != null && bitmap != null
                && this.bitmap.getWidth() == bitmap.getWidth()
                && this.bitmap.getHeight() == bitmap.getHeight();
        this.bitmap = bitmap;
        if (sameSize) {
            invalidate();
        } else {
            resetView();
        }
    }

    public void setGrid(GridSettings grid) {
        if (grid != null) this.grid = grid;
        invalidate();
    }

    public void setPickMode(boolean enabled) {
        this.pickMode = enabled;
        invalidate();
    }

    public boolean isPickMode() {
        return pickMode;
    }

    public void setOnColorPickedListener(OnColorPickedListener listener) {
        this.colorListener = listener;
    }

    public boolean hasImage() {
        return bitmap != null;
    }

    public void resetView() {
        userScale = 1f;
        translateX = 0f;
        translateY = 0f;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        clampPan();
        invalidate();
    }

    private float basePxPerMm() {
        float pad = PAPER_PADDING_DP * getResources().getDisplayMetrics().density;
        float fitW = Math.max(1f, getWidth() - 2f * pad);
        float fitH = Math.max(1f, getHeight() - 2f * pad);
        return Math.min(fitW / Math.max(1f, grid.paper.widthMm()),
                fitH / Math.max(1f, grid.paper.heightMm()));
    }

    private void updateLayout() {
        if (getWidth() <= 0 || getHeight() <= 0) {
            layout = null;
            return;
        }
        float scale = basePxPerMm() * userScale;
        float pageW = grid.paper.widthMm() * scale;
        float pageH = grid.paper.heightMm() * scale;
        float left = (getWidth() - pageW) / 2f + translateX;
        float top = (getHeight() - pageH) / 2f + translateY;

        layout = PaperLayout.compute(grid, left, top, pageW, pageH);
        if (bitmap != null) {
            layout.photoMatrix(photoMatrix, bitmap);
        }
    }

    private void clampPan() {
        if (getWidth() == 0 || getHeight() == 0) return;
        float scale = basePxPerMm() * userScale;
        float pageW = grid.paper.widthMm() * scale;
        float pageH = grid.paper.heightMm() * scale;
        float maxX = Math.max(0f, (pageW - getWidth()) / 2f);
        float maxY = Math.max(0f, (pageH - getHeight()) / 2f);
        translateX = clamp(translateX, -maxX, maxX);
        translateY = clamp(translateY, -maxY, maxY);
    }

    private void zoomAround(float targetScale, float focusX, float focusY) {
        if (layout == null || layout.page.width() < 1f) {
            userScale = targetScale;
            invalidate();
            return;
        }

        // Remember where the focus sits on the sheet before zooming.
        float fx = (focusX - layout.page.left) / layout.page.width();
        float fy = (focusY - layout.page.top) / layout.page.height();

        userScale = targetScale;
        float scale = basePxPerMm() * userScale;
        float pageW = grid.paper.widthMm() * scale;
        float pageH = grid.paper.heightMm() * scale;

        float desiredLeft = focusX - fx * pageW;
        float desiredTop = focusY - fy * pageH;
        translateX = desiredLeft - (getWidth() - pageW) / 2f;
        translateY = desiredTop - (getHeight() - pageH) / 2f;

        clampPan();
        invalidate();
    }

    private void sampleAt(float x, float y) {
        if (layout == null) updateLayout();
        if (layout == null || bitmap == null) return;
        if (!layout.draw.contains(x, y)) return;

        inverse.set(photoMatrix);
        if (!inverse.invert(inverse)) return;

        float[] point = {x, y};
        inverse.mapPoints(point);
        int px = (int) point[0];
        int py = (int) point[1];
        if (px < 0 || py < 0 || px >= bitmap.getWidth() || py >= bitmap.getHeight()) return;
        int color = bitmap.getPixel(px, py);
        if (colorListener != null) colorListener.onColorPicked(color);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (getWidth() == 0) return false;
        scaleDetector.onTouchEvent(event);
        if (!scaleDetector.isInProgress()) {
            gestureDetector.onTouchEvent(event);
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            performClick();
        }
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        updateLayout();
        if (layout == null) return;

        canvas.drawRect(layout.page, paperPaint);
        canvas.drawRect(layout.page, edgePaint);

        if (bitmap != null) {
            layout.drawPhoto(canvas, bitmap, bitmapPaint);
        }
        // Keep the on-screen grid hairline thin at every zoom level. The
        // exported image still uses the physical millimetre stroke width.
        float density = getResources().getDisplayMetrics().density;
        float fixedStroke = Math.max(1f, grid.strokeDp * density);
        GridRenderer.draw(canvas, layout, grid, fixedStroke, false);

        // Translucent ruler strips pinned to the visible top/left edges. They
        // show the numbers of the cells currently on screen and grow with the
        // page, so zooming makes the labels easier to read instead of losing
        // them off the paper edge.
        GridRenderer.drawViewportRulers(canvas, layout, grid,
                getWidth(), getHeight(), density);
    }

    private static float clamp(float value, float min, float max) {
        return value < min ? min : (value > max ? max : value);
    }
}
