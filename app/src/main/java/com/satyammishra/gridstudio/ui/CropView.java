package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;

/**
 * A fixed-size crop frame whose shape follows the drawing area of the sheet.
 *
 * <p>The frame never changes size or aspect once the paper is known: drag it
 * to move it around the photo. Pinch with two fingers to zoom the photo and
 * pan it underneath the frame. The frame can never leave the photo, so the
 * portion the artist picks is always a real region of the image.
 */
public class CropView extends View {

    public interface OnCropChangedListener {
        /**
         * @param fraction area of the photo kept, between 0 and 1.
         */
        void onCropChanged(float fraction);
    }

    private static final int NONE = 0;
    private static final int MOVE_FRAME = 1;
    private static final int TRANSFORM_IMAGE = 2;

    private static final float MAX_ZOOM_FACTOR = 8f;

    /** Fixed frame in view coordinates. */
    private final RectF frame = new RectF();
    /** Current visible rectangle of the bitmap in view coordinates. */
    private final RectF photo = new RectF();

    private final Paint photoPaint =
            new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint guidePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    @Nullable
    private Bitmap bitmap;
    @Nullable
    private OnCropChangedListener listener;

    private float aspect = 1f;
    private float density;
    private float cornerLength;

    private float scale = 1f;
    private float offsetX;
    private float offsetY;
    private float minScale = 1f;
    private float maxScale = 1f;
    private boolean framePlaced;

    private int mode = NONE;
    private float lastX;
    private float lastY;
    private float lastFocusX;
    private float lastFocusY;
    private float lastDistance;

    public CropView(Context context) {
        this(context, null);
    }

    public CropView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public CropView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setFocusable(true);
        setClickable(true);

        density = getResources().getDisplayMetrics().density;
        cornerLength = 18f * density;

        dimPaint.setColor(0xB8000000);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setColor(0xFFFFFFFF);
        borderPaint.setStrokeWidth(2f * density);

        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setColor(0x55FFFFFF);
        guidePaint.setStrokeWidth(1f * density);

        cornerPaint.setStyle(Paint.Style.STROKE);
        cornerPaint.setColor(0xFFFFFFFF);
        cornerPaint.setStrokeWidth(3f * density);
        cornerPaint.setStrokeCap(Paint.Cap.ROUND);
    }

    public void setOnCropChangedListener(@Nullable OnCropChangedListener listener) {
        this.listener = listener;
        if (listener != null && bitmap != null) listener.onCropChanged(fraction());
    }

    public void setAspect(float aspect) {
        if (aspect <= 0f || Float.isNaN(aspect) || Float.isInfinite(aspect)) return;
        if (Math.abs(this.aspect - aspect) < 0.0001f) return;
        this.aspect = aspect;
        placeFrame();
        if (bitmap != null) resetTransform();
    }

    public void setBitmap(@Nullable Bitmap bitmap) {
        this.bitmap = bitmap;
        framePlaced = false;
        placeFrame();
        resetTransform();
    }

    /** Area of the photo kept by the fixed frame, between 0 and 1. */
    public float fraction() {
        if (bitmap == null || scale <= 0f) return 1f;
        float photoArea = bitmap.getWidth() * scale * (bitmap.getHeight() * scale);
        if (photoArea <= 0f) return 1f;
        float value = (frame.width() * frame.height()) / photoArea;
        return Math.max(0f, Math.min(1f, value));
    }

    /**
     * Returns the selected part of the photo as a new bitmap, or null when the
     * photo has not loaded yet.
     */
    @Nullable
    public Bitmap cropBitmap() {
        if (bitmap == null || !framePlaced || scale <= 0f) return null;

        float inverse = 1f / scale;
        int left = Math.round((frame.left - offsetX) * inverse);
        int top = Math.round((frame.top - offsetY) * inverse);
        int right = Math.round((frame.right - offsetX) * inverse);
        int bottom = Math.round((frame.bottom - offsetY) * inverse);

        left = clampInt(0, bitmap.getWidth() - 1, left);
        top = clampInt(0, bitmap.getHeight() - 1, top);
        right = clampInt(left + 1, bitmap.getWidth(), right);
        bottom = clampInt(top + 1, bitmap.getHeight(), bottom);

        try {
            return Bitmap.createBitmap(bitmap, left, top, right - left, bottom - top);
        } catch (IllegalArgumentException | OutOfMemoryError failure) {
            return null;
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        placeFrame();
        if (bitmap != null) resetTransform();
    }

    /**
     * Places the frame once, centred in the view, at the largest size that fits
     * the sheet's drawing-area aspect. Its size never depends on the photo, so
     * zooming the image cannot change the crop shape.
     */
    private void placeFrame() {
        if (getWidth() <= 0 || getHeight() <= 0) return;

        float padding = 16f * density;
        float availableW = Math.max(1f, getWidth() - 2f * padding);
        float availableH = Math.max(1f, getHeight() - 2f * padding);

        float width = availableW;
        float height = width / aspect;
        if (height > availableH) {
            height = availableH;
            width = height * aspect;
        }

        // Leave a margin around the fixed frame so it can be dragged freely.
        width *= 0.8f;
        height *= 0.8f;

        float left = (getWidth() - width) / 2f;
        float top = (getHeight() - height) / 2f;
        frame.set(left, top, left + width, top + height);
        framePlaced = true;
    }

    private void resetTransform() {
        if (bitmap == null || !framePlaced) {
            invalidate();
            return;
        }

        float bitmapW = bitmap.getWidth();
        float bitmapH = bitmap.getHeight();

        // Smallest zoom still keeps the fixed frame covered by the photo.
        minScale = Math.max(frame.width() / bitmapW, frame.height() / bitmapH);
        if (minScale <= 0f || Float.isNaN(minScale) || Float.isInfinite(minScale)) {
            minScale = 1f;
        }

        // Start with the photo filling the whole stage, not just the frame.
        // That leaves spare image on both axes, so the fixed frame can be
        // dragged horizontally and vertically from the first touch.
        float coverView = Math.max(getWidth() / bitmapW, getHeight() / bitmapH);
        float homeScale = Math.max(minScale, coverView);
        maxScale = homeScale * MAX_ZOOM_FACTOR;

        scale = homeScale;
        offsetX = frame.centerX() - bitmapW * scale / 2f;
        offsetY = frame.centerY() - bitmapH * scale / 2f;
        clampImage();
        notifyChanged();
        invalidate();
    }

    /** Keeps the frame fully covered by the photo after a zoom or pan. */
    private void clampImage() {
        if (bitmap == null || !framePlaced) return;

        scale = clamp(scale, minScale, maxScale);
        float width = bitmap.getWidth() * scale;
        float height = bitmap.getHeight() * scale;

        offsetX = clamp(offsetX, frame.right - width, frame.left);
        offsetY = clamp(offsetY, frame.bottom - height, frame.top);
        photo.set(offsetX, offsetY, offsetX + width, offsetY + height);
    }

    private void notifyChanged() {
        if (listener != null) listener.onCropChanged(fraction());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (bitmap == null || !framePlaced) return;

        photo.set(offsetX, offsetY,
                offsetX + bitmap.getWidth() * scale,
                offsetY + bitmap.getHeight() * scale);

        int save = canvas.save();
        canvas.clipRect(0f, 0f, getWidth(), getHeight());
        canvas.drawBitmap(bitmap, null, photo, photoPaint);
        canvas.restoreToCount(save);

        // Dim everything outside the fixed frame, including the view margins.
        canvas.drawRect(0f, 0f, getWidth(), frame.top, dimPaint);
        canvas.drawRect(0f, frame.bottom, getWidth(), getHeight(), dimPaint);
        canvas.drawRect(0f, frame.top, frame.left, frame.bottom, dimPaint);
        canvas.drawRect(frame.right, frame.top, getWidth(), frame.bottom, dimPaint);

        canvas.drawRect(frame, borderPaint);

        float thirdW = frame.width() / 3f;
        float thirdH = frame.height() / 3f;
        canvas.drawLine(frame.left + thirdW, frame.top,
                frame.left + thirdW, frame.bottom, guidePaint);
        canvas.drawLine(frame.left + thirdW * 2f, frame.top,
                frame.left + thirdW * 2f, frame.bottom, guidePaint);
        canvas.drawLine(frame.left, frame.top + thirdH,
                frame.right, frame.top + thirdH, guidePaint);
        canvas.drawLine(frame.left, frame.top + thirdH * 2f,
                frame.right, frame.top + thirdH * 2f, guidePaint);

        drawCorners(canvas);
    }

    /** Fixed corner brackets make it clear the frame moves but never resizes. */
    private void drawCorners(Canvas canvas) {
        float l = frame.left;
        float t = frame.top;
        float r = frame.right;
        float b = frame.bottom;
        float len = Math.min(cornerLength, Math.min(frame.width(), frame.height()) / 4f);

        canvas.drawLine(l, t, l + len, t, cornerPaint);
        canvas.drawLine(l, t, l, t + len, cornerPaint);
        canvas.drawLine(r, t, r - len, t, cornerPaint);
        canvas.drawLine(r, t, r, t + len, cornerPaint);
        canvas.drawLine(l, b, l + len, b, cornerPaint);
        canvas.drawLine(l, b, l, b - len, cornerPaint);
        canvas.drawLine(r, b, r - len, b, cornerPaint);
        canvas.drawLine(r, b, r, b - len, cornerPaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (bitmap == null || !framePlaced) return false;

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mode = MOVE_FRAME;
                lastX = event.getX();
                lastY = event.getY();
                disallowIntercept(true);
                return true;

            case MotionEvent.ACTION_POINTER_DOWN:
                if (event.getPointerCount() >= 2) {
                    mode = TRANSFORM_IMAGE;
                    beginTransform(event);
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                if (mode == TRANSFORM_IMAGE && event.getPointerCount() >= 2) {
                    transformImage(event);
                    return true;
                }
                if (mode == MOVE_FRAME) {
                    moveFrame(event.getX() - lastX, event.getY() - lastY);
                    lastX = event.getX();
                    lastY = event.getY();
                    return true;
                }
                return false;

            case MotionEvent.ACTION_POINTER_UP:
                // Continue moving the frame with the finger that stays down.
                if (event.getPointerCount() - 1 == 1) {
                    int keep = event.getActionIndex() == 0 ? 1 : 0;
                    lastX = event.getX(keep);
                    lastY = event.getY(keep);
                    mode = MOVE_FRAME;
                } else {
                    mode = NONE;
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                mode = NONE;
                disallowIntercept(false);
                if (event.getActionMasked() == MotionEvent.ACTION_UP) performClick();
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void moveFrame(float dx, float dy) {
        if (bitmap == null) return;

        float minLeft = Math.max(offsetX, 0f);
        float maxLeft = Math.min(offsetX + bitmap.getWidth() * scale - frame.width(),
                getWidth() - frame.width());
        float minTop = Math.max(offsetY, 0f);
        float maxTop = Math.min(offsetY + bitmap.getHeight() * scale - frame.height(),
                getHeight() - frame.height());

        float left = clamp(frame.left + dx, minLeft, maxLeft);
        float top = clamp(frame.top + dy, minTop, maxTop);
        if (left == frame.left && top == frame.top) return;

        frame.offsetTo(left, top);
        notifyChanged();
        invalidate();
    }

    private void beginTransform(MotionEvent event) {
        lastFocusX = (event.getX(0) + event.getX(1)) / 2f;
        lastFocusY = (event.getY(0) + event.getY(1)) / 2f;
        lastDistance = distance(event);
    }

    private void transformImage(MotionEvent event) {
        float focusX = (event.getX(0) + event.getX(1)) / 2f;
        float focusY = (event.getY(0) + event.getY(1)) / 2f;
        float distance = distance(event);

        if (lastDistance > 1f && distance > 1f) {
            float target = clamp(scale * (distance / lastDistance), minScale, maxScale);
            float bitmapX = (focusX - offsetX) / scale;
            float bitmapY = (focusY - offsetY) / scale;
            scale = target;
            offsetX = focusX - bitmapX * scale;
            offsetY = focusY - bitmapY * scale;
        }

        // Moving the two-finger midpoint pans the photo under the frame.
        offsetX += focusX - lastFocusX;
        offsetY += focusY - lastFocusY;
        clampImage();

        lastFocusX = focusX;
        lastFocusY = focusY;
        lastDistance = distance;
        notifyChanged();
        invalidate();
    }

    private float distance(MotionEvent event) {
        float dx = event.getX(1) - event.getX(0);
        float dy = event.getY(1) - event.getY(0);
        return (float) Math.hypot(dx, dy);
    }

    private void disallowIntercept(boolean disallow) {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(disallow);
    }

    private static float clamp(float value, float min, float max) {
        if (max < min) return max;
        return value < min ? min : (value > max ? max : value);
    }

    private static int clampInt(int min, int max, int value) {
        if (max < min) return min;
        return value < min ? min : (value > max ? max : value);
    }
}
