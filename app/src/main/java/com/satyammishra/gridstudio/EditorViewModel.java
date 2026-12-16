package com.satyammishra.gridstudio;

import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.satyammishra.gridstudio.imaging.EffectsEngine;
import com.satyammishra.gridstudio.io.ImageStore;
import com.satyammishra.gridstudio.io.PhotoLibrary;
import com.satyammishra.gridstudio.model.GridSettings;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/**
 * Owns the decoded photo, the effect pipeline and the shared grid settings.
 * Surviving configuration changes here means rotating the device never
 * re-decodes or re-processes the image.
 */
public class EditorViewModel extends ViewModel {

    /** Working resolution: detailed enough for export, light enough for old phones. */
    public static final int MAX_DIMENSION = 1920;

    private final MutableLiveData<Bitmap> display = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(Boolean.FALSE);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Integer> gridRevision = new MutableLiveData<>(0);
    private final MutableLiveData<Integer> recentsRevision = new MutableLiveData<>(0);

    public final GridSettings grid = new GridSettings();

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor;

    private Bitmap source;
    private Bitmap preview;
    private int effectIndex = 0;
    private int effectStrength = 100;
    private volatile int token = 0;
    private boolean restored = false;

    public EditorViewModel() {
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "gridstudio-imaging");
            thread.setPriority(Thread.NORM_PRIORITY - 1);
            return thread;
        };
        executor = Executors.newSingleThreadExecutor(factory);
    }

    public LiveData<Bitmap> display() {
        return display;
    }

    public LiveData<Boolean> busy() {
        return busy;
    }

    public LiveData<String> error() {
        return error;
    }

    public void clearError() {
        error.setValue(null);
    }

    public LiveData<Integer> gridRevision() {
        return gridRevision;
    }

    /** Bumped after a photo has been copied into the recents folder. */
    public LiveData<Integer> recentsRevision() {
        return recentsRevision;
    }

    public boolean hasImage() {
        return preview != null;
    }

    public Bitmap source() {
        return source;
    }

    public Bitmap preview() {
        return preview;
    }

    public int effectIndex() {
        return effectIndex;
    }

    public int effectStrength() {
        return effectStrength;
    }

    public void ensureRestored(Context context) {
        if (restored) return;
        restored = true;
        grid.set(Prefs.loadGrid(context));
        effectIndex = Prefs.effect(context);
        effectStrength = Prefs.strength(context);
        restoreLastPhoto(context);
    }

    /**
     * Reopens the last photo from private storage. This is what makes the
     * editor survive a full app restart, not just a rotation.
     */
    private void restoreLastPhoto(Context context) {
        String path = Prefs.lastPhoto(context);
        if (path == null) return;
        File file = new File(path);
        if (!file.exists()) {
            Prefs.clearLastPhoto(context);
            return;
        }
        load(context, Uri.fromFile(file), false);
    }

    public void persistGrid(Context context) {
        Prefs.saveGrid(context.getApplicationContext(), grid);
        notifyGridChanged();
    }

    public void notifyGridChanged() {
        Integer current = gridRevision.getValue();
        gridRevision.setValue(current == null ? 1 : current + 1);
    }

    public void load(Context context, Uri uri) {
        load(context, uri, true);
    }

    /**
     * @param remember when true, a private copy is kept so the photo can be
     *                 reopened after a restart and shown under Recents.
     */
    public void load(Context context, Uri uri, boolean remember) {
        final Context app = context.getApplicationContext();
        final int myToken = ++token;
        busy.setValue(Boolean.TRUE);

        executor.execute(() -> {
            if (myToken != token) return;
            final boolean managed = PhotoLibrary.isManaged(app, uri);
            Bitmap decoded;
            Bitmap processed;
            try {
                decoded = ImageStore.decode(app, uri, MAX_DIMENSION);
                processed = EffectsEngine.apply(decoded, effectIndex, effectStrength);
            } catch (Exception | OutOfMemoryError failure) {
                mainHandler.post(() -> {
                    if (myToken == token) {
                        busy.setValue(Boolean.FALSE);
                        error.setValue("decode");
                        // A corrupt private copy should not fail on every launch.
                        if (managed) Prefs.clearLastPhoto(app);
                    }
                });
                return;
            }

            if (myToken != token) return;
            File saved = null;
            if (managed) {
                // Reopening a private copy still counts as "last used", so
                // refresh its timestamp and keep it at the front of Recents.
                saved = new File(uri.getPath());
                saved.setLastModified(System.currentTimeMillis());
            } else if (remember) {
                try {
                    saved = PhotoLibrary.remember(app, decoded);
                } catch (IOException | OutOfMemoryError ignored) {
                    // The photo still opens for this session; it just
                    // cannot be restored next time.
                }
            }

            final Bitmap newSource = decoded;
            final Bitmap newPreview = processed;
            final File savedFile = saved;
            mainHandler.post(() -> {
                if (myToken != token) return;
                source = newSource;
                preview = newPreview;
                display.setValue(newPreview);
                busy.setValue(Boolean.FALSE);

                if (savedFile != null) {
                    Prefs.setLastPhoto(app, savedFile.getAbsolutePath());
                    Integer revision = recentsRevision.getValue();
                    recentsRevision.setValue(revision == null ? 1 : revision + 1);
                }
            });
        });
    }

    public void setEffect(Context context, int index, int strength) {
        effectIndex = Math.max(0, Math.min(EffectsEngine.COUNT - 1, index));
        effectStrength = Math.max(0, Math.min(100, strength));
        Prefs.saveEffect(context.getApplicationContext(), effectIndex, effectStrength);

        final Bitmap base = source;
        if (base == null) return;

        final int myToken = ++token;
        final int requestedIndex = effectIndex;
        final int requestedStrength = effectStrength;
        busy.setValue(Boolean.TRUE);

        executor.execute(() -> {
            if (myToken != token) return;
            Bitmap processed;
            try {
                processed = EffectsEngine.apply(base, requestedIndex, requestedStrength);
            } catch (Exception | OutOfMemoryError failure) {
                mainHandler.post(() -> {
                    if (myToken == token) {
                        busy.setValue(Boolean.FALSE);
                        error.setValue("effect");
                    }
                });
                return;
            }

            final Bitmap newPreview = processed;
            mainHandler.post(() -> {
                if (myToken != token) return;
                preview = newPreview;
                display.setValue(newPreview);
                busy.setValue(Boolean.FALSE);
            });
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        ++token;
        executor.shutdownNow();
        source = null;
        preview = null;
    }
}
