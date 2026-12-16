package com.satyammishra.gridstudio.io;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Keeps the photos the artist has used in the app's private storage.
 *
 * <p>The system photo picker only grants access to a photo for the current
 * session, which is why the previous version lost the image after a restart.
 * Copying the decoded photo here gives the app a stable file to reopen, and
 * the same folder powers the Recent images sheet.
 *
 * <p>Nothing is uploaded and nothing is shared: the folder lives inside
 * {@code files/recents} and is removed with the app.
 */
public final class PhotoLibrary {

    /** How many recent photos the app keeps. */
    public static final int MAX_RECENTS = 20;

    private static final String FOLDER = "recents";
    private static final String PREFIX = "photo_";
    private static final String SUFFIX = ".png";

    private PhotoLibrary() {
    }

    public static File dir(Context context) {
        File dir = new File(context.getApplicationContext().getFilesDir(), FOLDER);
        if (!dir.exists() && !dir.mkdirs()) {
            // A missing folder is not fatal; list() just stays empty.
            return dir;
        }
        return dir;
    }

    /**
     * Writes a compressed copy of {@code bitmap} and returns the new file.
     * Call from a background thread: it does disk I/O and PNG encoding.
     */
    public static File remember(Context context, Bitmap bitmap) throws IOException {
        if (bitmap == null) throw new IOException("No bitmap to remember");
        File dir = dir(context);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Cannot create the recent-photo folder");
        }

        File file;
        do {
            file = new File(dir, PREFIX + System.currentTimeMillis() + SUFFIX);
        } while (file.exists());

        boolean written = false;
        try (FileOutputStream out = new FileOutputStream(file)) {
            written = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        } finally {
            if (!written) file.delete();
        }
        if (!written) throw new IOException("PNG encoding failed");

        prune(context);
        return file;
    }

    /** Newest first. */
    public static List<File> list(Context context) {
        File[] files = dir(context).listFiles(
                (folder, name) -> name.startsWith(PREFIX) && (name.endsWith(SUFFIX) || name.endsWith(".jpg")));
        List<File> result = new ArrayList<>();
        if (files != null) {
            Collections.addAll(result, files);
        }
        result.sort((a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return result;
    }

    public static File latest(Context context) {
        List<File> files = list(context);
        return files.isEmpty() ? null : files.get(0);
    }

    public static void prune(Context context) {
        List<File> files = list(context);
        for (int i = MAX_RECENTS; i < files.size(); i++) {
            delete(context, files.get(i));
        }
    }

    public static void clear(Context context) {
        for (File file : list(context)) {
            delete(context, file);
        }
    }

    /**
     * Deletes a private recent photo, but only when the file really lives in
     * this app's {@code files/recents} folder. Gallery copies and any other
     * file are never touched. Returns true when the file was removed.
     */
    public static boolean delete(Context context, File file) {
        if (file == null) return false;
        try {
            String root = dir(context).getCanonicalPath() + File.separator;
            String path = file.getCanonicalPath();
            if (!path.startsWith(root)) return false;
            return file.delete();
        } catch (IOException | IllegalArgumentException ignored) {
            return false;
        }
    }

    /** Small decode for the recent-photos thumbnails. */
    public static Bitmap thumbnail(File file, int maxDimension) {
        if (file == null || !file.exists()) return null;

        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;

        int sample = 1;
        while (Math.max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDimension) {
            sample *= 2;
        }

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        options.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }

    /** True when {@code uri} already points inside the private recents folder. */
    public static boolean isManaged(Context context, Uri uri) {
        if (uri == null || !"file".equals(uri.getScheme()) || uri.getPath() == null) {
            return false;
        }
        try {
            String root = dir(context).getCanonicalPath() + File.separator;
            String path = new File(uri.getPath()).getCanonicalPath();
            return path.startsWith(root);
        } catch (IOException | IllegalArgumentException ignored) {
            return false;
        }
    }
}
