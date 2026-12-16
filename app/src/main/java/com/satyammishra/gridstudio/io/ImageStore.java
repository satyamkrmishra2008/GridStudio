package com.satyammishra.gridstudio.io;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import androidx.core.content.FileProvider;
import androidx.exifinterface.media.ExifInterface;

import com.satyammishra.gridstudio.imaging.GridRenderer;
import com.satyammishra.gridstudio.imaging.PaperLayout;
import com.satyammishra.gridstudio.model.GridSettings;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * All bitmap I/O for the app: decoding with EXIF orientation, rendering the
 * final image, saving through MediaStore, and preparing files for sharing.
 */
public final class ImageStore {

    private ImageStore() {
    }

    public static Bitmap decode(Context context, Uri uri, int maxDimension) throws IOException {
        if (uri == null) throw new IOException("No image URI");

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = open(context, uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw new IOException("Unreadable image");
        }

        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDimension) {
            sample *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;

        Bitmap bitmap;
        try (InputStream in = open(context, uri)) {
            bitmap = BitmapFactory.decodeStream(in, null, options);
        }
        if (bitmap == null) throw new IOException("Decode failed");

        bitmap = applyOrientation(context, uri, bitmap);

        int longest = Math.max(bitmap.getWidth(), bitmap.getHeight());
        if (longest > maxDimension) {
            float scale = maxDimension / (float) longest;
            Bitmap scaled = Bitmap.createScaledBitmap(bitmap,
                    Math.max(1, Math.round(bitmap.getWidth() * scale)),
                    Math.max(1, Math.round(bitmap.getHeight() * scale)), true);
            if (scaled != bitmap) {
                bitmap.recycle();
                bitmap = scaled;
            }
        }
        return bitmap;
    }

    private static InputStream open(Context context, Uri uri) throws IOException {
        InputStream in = context.getContentResolver().openInputStream(uri);
        if (in == null) throw new IOException("Cannot open " + uri);
        return in;
    }

    private static Bitmap applyOrientation(Context context, Uri uri, Bitmap bitmap) {
        Matrix matrix = new Matrix();
        try (InputStream in = open(context, uri)) {
            ExifInterface exif = new ExifInterface(in);
            int orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.setScale(-1f, 1f);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.setRotate(180f);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.setScale(1f, -1f);
                    break;
                case ExifInterface.ORIENTATION_TRANSPOSE:
                    matrix.setRotate(90f);
                    matrix.postScale(-1f, 1f);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.setRotate(90f);
                    break;
                case ExifInterface.ORIENTATION_TRANSVERSE:
                    matrix.setRotate(-90f);
                    matrix.postScale(-1f, 1f);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.setRotate(-90f);
                    break;
                default:
                    return bitmap;
            }
        } catch (IOException | RuntimeException ignored) {
            return bitmap;
        }

        try {
            Bitmap rotated = Bitmap.createBitmap(bitmap, 0, 0,
                    bitmap.getWidth(), bitmap.getHeight(), matrix, true);
            if (rotated != bitmap) {
                bitmap.recycle();
            }
            return rotated;
        } catch (OutOfMemoryError | IllegalArgumentException error) {
            return bitmap;
        }
    }

    /**
     * Renders the printed sheet: white paper, a full-bleed photo, the grid,
     * and translucent number rulers along the top and left paper edges.
     *
     * <p>Resolution targets 300 dpi for A4-sized sheets and is capped at about
     * 16 megapixels for the largest sizes, which keeps an A0 export within a
     * normal phone's memory budget while still printing respectably.
     */
    public static Bitmap render(Bitmap base, GridSettings grid, boolean withGrid) {
        float widthMm = grid.paper.widthMm();
        float heightMm = grid.paper.heightMm();
        double area = (double) widthMm * heightMm;

        float pxPerMm = (float) Math.min(300.0 / 25.4, Math.sqrt(16_000_000.0 / area));
        pxPerMm = Math.max(2f, pxPerMm);

        int outW = Math.max(1, Math.round(widthMm * pxPerMm));
        int outH = Math.max(1, Math.round(heightMm * pxPerMm));

        Bitmap out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        canvas.drawColor(0xFFFFFFFF);

        // Without the grid there are no numbers, so hide the label strips and
        // let the photo use the whole sheet.
        GridSettings layoutSettings = grid;
        if (!withGrid && grid.labels) {
            layoutSettings = grid.copy();
            layoutSettings.labels = false;
        }
        PaperLayout layout = PaperLayout.compute(layoutSettings, 0f, 0f, outW, outH);
        Paint photoPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        layout.drawPhoto(canvas, base, photoPaint);

        if (withGrid) {
            GridRenderer.draw(canvas, layout, grid);
        }
        return out;
    }

    public static Uri saveToGallery(Context context, Bitmap bitmap, String displayName, GridSettings grid)
            throws IOException {
        ContentResolver resolver = context.getContentResolver();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, displayName);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/Grid Studio");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);

            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new IOException("MediaStore rejected the insert");

            boolean published = false;
            try {
                try (OutputStream out = resolver.openOutputStream(uri)) {
                    if (out == null) throw new IOException("No output stream");
                    writePrint(bitmap, grid, out);
                }
                ContentValues done = new ContentValues();
                done.put(MediaStore.Images.Media.IS_PENDING, 0);
                if (resolver.update(uri, done, null, null) < 1) {
                    throw new IOException("Could not publish image");
                }
                published = true;
                return uri;
            } finally {
                if (!published) resolver.delete(uri, null, null);
            }
        }

        File dir = new File(Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_PICTURES), "Grid Studio");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create the pictures folder");
        }
        File file = new File(dir, displayName);
        try (FileOutputStream out = new FileOutputStream(file)) {
            writePrint(bitmap, grid, out);
        } catch (IOException | RuntimeException | OutOfMemoryError failure) {
            file.delete();
            throw failure;
        }

        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, displayName);
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.DATA, file.getAbsolutePath());
        Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        return uri != null ? uri : Uri.fromFile(file);
    }

    /** Writes a shareable PNG into the FileProvider-backed cache folder. */
    public static Uri shareToCache(Context context, Bitmap bitmap, String name, GridSettings grid) throws IOException {
        File dir = new File(context.getCacheDir(), "shared");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create the share folder");
        }
        File file = new File(dir, name);
        try (FileOutputStream out = new FileOutputStream(file)) {
            writePrint(bitmap, grid, out);
        } catch (IOException | RuntimeException | OutOfMemoryError failure) {
            file.delete();
            throw failure;
        }
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", file);
    }

    private static void writePrint(Bitmap bitmap, GridSettings grid, OutputStream out)
            throws IOException {
        PrintPng png = new PrintPng(out, bitmap.getWidth(), bitmap.getHeight(),
                grid.paper.widthMm(), grid.paper.heightMm());
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, png)) {
            throw new IOException("PNG encoding failed");
        }
    }

    public static Uri saveCrop(Context context, Bitmap bitmap) throws IOException {
        File dir = new File(context.getCacheDir(), "crop");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create the crop folder");
        }
        File file = new File(dir, "crop_" + System.currentTimeMillis() + ".png");
        try (FileOutputStream out = new FileOutputStream(file)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                throw new IOException("PNG encoding failed");
            }
        }
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", file);
    }

    /** Removes temporary crop files from earlier sessions. */
    public static void clearCrops(Context context) {
        File dir = new File(context.getCacheDir(), "crop");
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File file : files) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    public static File newCaptureFile(Context context) throws IOException {
        File dir = new File(context.getCacheDir(), "capture");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create the capture folder");
        }
        return File.createTempFile("shot_", ".jpg", dir);
    }

    public static Uri uriForCapture(Context context, File file) {
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".fileprovider", file);
    }

    public static Bitmap scaleTo(Bitmap source, int maxDimension) {
        int longest = Math.max(source.getWidth(), source.getHeight());
        if (longest <= maxDimension) return source;
        float scale = maxDimension / (float) longest;
        return Bitmap.createScaledBitmap(source,
                Math.max(1, Math.round(source.getWidth() * scale)),
                Math.max(1, Math.round(source.getHeight() * scale)), true);
    }

    public static String newFileName() {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        return "GridStudio_" + stamp + ".png";
    }

    public static String hex(int color) {
        return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
    }
}
