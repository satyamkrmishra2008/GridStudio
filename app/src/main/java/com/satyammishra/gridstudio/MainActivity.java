package com.satyammishra.gridstudio;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.splashscreen.SplashScreen;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.snackbar.Snackbar;
import com.satyammishra.gridstudio.databinding.ActivityMainBinding;
import com.satyammishra.gridstudio.imaging.PaperLayout;
import com.satyammishra.gridstudio.io.ImageStore;
import com.satyammishra.gridstudio.model.GridSettings;
import com.satyammishra.gridstudio.ui.EffectsSheet;
import com.satyammishra.gridstudio.ui.GridSheet;
import com.satyammishra.gridstudio.ui.InfoSheet;
import com.satyammishra.gridstudio.ui.PaletteSheet;
import com.satyammishra.gridstudio.ui.PaperSheet;
import com.satyammishra.gridstudio.ui.RecentsSheet;
import com.satyammishra.gridstudio.ui.SampleSheet;
import com.satyammishra.gridstudio.ui.SaveSheet;
import com.satyammishra.gridstudio.ui.Ui;

import java.io.File;
import java.io.IOException;

/**
 * The single activity that hosts the editor. All heavy image work lives in
 * {@link EditorViewModel}; the sheets only mutate shared state.
 */
public class MainActivity extends AppCompatActivity
        implements SaveSheet.Host, PaperSheet.Host, RecentsSheet.Host {

    private ActivityMainBinding binding;
    private EditorViewModel viewModel;
    private Uri sourceUri;
    private File captureFile;
    private boolean saving;
    private boolean pendingIncludeGrid = true;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null) return;
                sourceUri = uri;
                startCrop(uri);
            });

    private final ActivityResultLauncher<Uri> takePhoto =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (!Boolean.TRUE.equals(success) || captureFile == null) {
                    clearCapture();
                    return;
                }
                sourceUri = ImageStore.uriForCapture(this, captureFile);
                startCrop(sourceUri);
            });

    private final ActivityResultLauncher<Intent> cropPhoto =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        clearCapture();
                        if (result.getResultCode() != Activity.RESULT_OK
                                || result.getData() == null) {
                            return;
                        }
                        String raw = result.getData()
                                .getStringExtra(CropActivity.EXTRA_RESULT);
                        if (raw == null || raw.isEmpty()) return;
                        sourceUri = Uri.parse(raw);
                        viewModel.load(this, sourceUri);
                    });

    private final ActivityResultLauncher<String> requestStorage =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    performSave(pendingIncludeGrid);
                } else {
                    snack(getString(R.string.storage_needed));
                }
            });

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (captureFile != null) out.putString("shot", captureFile.getName());
        out.putBoolean("includeGrid", pendingIncludeGrid);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            String shot = savedInstanceState.getString("shot");
            if (shot != null) captureFile = new File(new File(getCacheDir(), "capture"), shot);
            pendingIncludeGrid = savedInstanceState.getBoolean("includeGrid", true);
        }

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(EditorViewModel.class);
        viewModel.ensureRestored(this);

        EdgeToEdge.enable(this);
        applyInsets();
        wireToolbar();
        wireActions();
        observeViewModel();

        binding.canvas.setGrid(viewModel.grid);
        binding.canvas.setOnColorPickedListener(color -> {
            binding.canvas.setPickMode(false);
            SampleSheet.newInstance(color).show(getSupportFragmentManager(), "sample");
        });

        updateThemeMenuTitle();
        binding.toolbar.setSubtitle(R.string.app_tagline);
        updateEmptyState(viewModel.preview() != null);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.canvas.isPickMode()) {
                    binding.canvas.setPickMode(false);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });
    }

    private void applyInsets() {
        View root = binding.getRoot();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.content.setPadding(0, bars.top, 0, 0);

            ViewGroup.MarginLayoutParams params =
                    (ViewGroup.MarginLayoutParams) binding.bottomBar.getLayoutParams();
            int margin = Ui.dp(this, 12);
            if (params.bottomMargin != margin + bars.bottom) {
                params.bottomMargin = margin + bars.bottom;
                binding.bottomBar.setLayoutParams(params);
            }
            return windowInsets;
        });
    }

    private void wireToolbar() {
        binding.toolbar.setOnMenuItemClickListener(this::onMenuItemClicked);
    }

    private boolean onMenuItemClicked(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_open) {
            openPaperSheet();
            return true;
        } else if (id == R.id.action_recents) {
            new RecentsSheet().show(getSupportFragmentManager(), "recents");
            return true;
        } else if (id == R.id.action_feedback) {
            sendFeedback();
            return true;
        } else if (id == R.id.action_camera) {
            takePhoto();
            return true;
        } else if (id == R.id.action_sample) {
            toggleSampleMode();
            return true;
        } else if (id == R.id.action_reset) {
            binding.canvas.resetView();
            snack(getString(R.string.view_reset));
            return true;
        } else if (id == R.id.action_theme) {
            toggleTheme();
            return true;
        } else if (id == R.id.action_about) {
            InfoSheet.newInstance(R.string.about_title, R.string.about_body)
                    .show(getSupportFragmentManager(), "about");
            return true;
        } else if (id == R.id.action_privacy) {
            InfoSheet.newInstance(R.string.privacy_title, R.string.privacy_body)
                    .show(getSupportFragmentManager(), "privacy");
            return true;
        }
        return false;
    }

    private void wireActions() {
        binding.emptyChoose.setOnClickListener(v -> openPaperSheet());
        binding.emptyCamera.setOnClickListener(v -> takePhoto());

        binding.btnPhoto.setOnClickListener(v -> openPaperSheet());
        binding.btnGrid.setOnClickListener(v -> {
            if (requireImage()) {
                new GridSheet().show(getSupportFragmentManager(), "grid");
            }
        });
        binding.btnEffect.setOnClickListener(v -> {
            if (requireImage()) {
                new EffectsSheet().show(getSupportFragmentManager(), "effects");
            }
        });
        binding.btnPalette.setOnClickListener(v -> {
            if (requireImage()) {
                new PaletteSheet().show(getSupportFragmentManager(), "palette");
            }
        });
        binding.btnSave.setOnClickListener(v -> {
            if (requireImage()) {
                new SaveSheet().show(getSupportFragmentManager(), "save");
            }
        });
        binding.btnShare.setOnClickListener(v -> {
            if (requireImage()) shareImage();
        });
    }

    private void observeViewModel() {
        viewModel.display().observe(this, bitmap -> {
            binding.canvas.setBitmap(bitmap);
            updateEmptyState(bitmap != null);
        });

        viewModel.busy().observe(this, busy -> updateBusyState());

        viewModel.error().observe(this, error -> {
            if (error == null) return;
            snack(getString("effect".equals(error)
                    ? R.string.effect_apply_failed : R.string.open_failed));
            viewModel.clearError();
        });

        viewModel.gridRevision().observe(this, revision ->
                binding.canvas.setGrid(viewModel.grid));
    }

    private void openRecent(File file) {
        if (file == null || !file.exists()) {
            snack(getString(R.string.recent_open_failed));
            return;
        }
        sourceUri = Uri.fromFile(file);
        viewModel.load(this, sourceUri, false);
    }

    @Override
    public void onRecentSelected(File file) {
        openRecent(file);
    }

    /**
     * Opens the user's email app with the developer address filled in, so a
     * suggestion or bug report can be sent without leaving the flow.
     */
    private void sendFeedback() {
        Intent mail = new Intent(Intent.ACTION_SENDTO, Uri.fromParts(
                "mailto", getString(R.string.feedback_email), null));
        mail.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.feedback_subject));
        mail.putExtra(Intent.EXTRA_TEXT, getString(R.string.feedback_body));
        try {
            startActivity(Intent.createChooser(mail, getString(R.string.feedback_chooser)));
        } catch (ActivityNotFoundException error) {
            snack(getString(R.string.feedback_no_app));
        }
    }

    private void updateEmptyState(boolean hasImage) {
        binding.emptyState.setVisibility(hasImage ? View.GONE : View.VISIBLE);
    }

    private void updateBusyState() {
        boolean busy = saving || Boolean.TRUE.equals(viewModel.busy().getValue());
        binding.busy.setVisibility(busy ? View.VISIBLE : View.GONE);
        binding.btnEffect.setEnabled(!busy);
        binding.btnPalette.setEnabled(!busy);
        binding.btnSave.setEnabled(!busy);
        binding.btnShare.setEnabled(!busy);
    }

    private boolean requireImage() {
        if (viewModel.hasImage()) return true;
        snack(getString(R.string.choose_first));
        return false;
    }

    private void openPaperSheet() {
        new PaperSheet().show(getSupportFragmentManager(), "paper");
    }

    @Override
    public void onChoosePhoto() {
        openPhotoPicker();
    }

    @Override
    public void onTakePhoto() {
        takePhoto();
    }

    private void openPhotoPicker() {
        try {
            pickPhoto.launch(new PickVisualMediaRequest.Builder()
                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build());
        } catch (ActivityNotFoundException error) {
            snack(getString(R.string.open_failed));
        }
    }

    private void clearCapture() {
        if (captureFile != null) {
            captureFile.delete();
            captureFile = null;
        }
    }

    private void takePhoto() {
        try {
            captureFile = ImageStore.newCaptureFile(this);
            takePhoto.launch(ImageStore.uriForCapture(this, captureFile));
        } catch (IOException | ActivityNotFoundException | SecurityException error) {
            clearCapture();
            snack(getString(R.string.camera_missing));
        }
    }

    /**
     * Opens the portion picker before the photo reaches the grid, so the
     * artist chooses how much of the image is drawn on the sheet.
     */
    private void startCrop(Uri uri) {
        if (uri == null) return;
        GridSettings grid = viewModel.grid;
        Intent intent = new Intent(this, CropActivity.class);
        intent.putExtra(CropActivity.EXTRA_URI, uri.toString());
        intent.putExtra(CropActivity.EXTRA_ASPECT, PaperLayout.drawAspect(grid));
        intent.putExtra(CropActivity.EXTRA_SUMMARY, getString(R.string.crop_summary,
                grid.paper.dimensionLabel(), grid.columns(), grid.rows()));
        try {
            cropPhoto.launch(intent);
        } catch (ActivityNotFoundException error) {
            clearCapture();
            snack(getString(R.string.open_failed));
        }
    }

    private void toggleSampleMode() {
        if (!requireImage()) return;
        boolean enable = !binding.canvas.isPickMode();
        binding.canvas.setPickMode(enable);
        if (enable) snack(getString(R.string.sample_hint));
    }

    private void toggleTheme() {
        boolean dark = isDark();
        Prefs.setThemeMode(this, dark ? Prefs.THEME_LIGHT : Prefs.THEME_DARK);
        AppCompatDelegate.setDefaultNightMode(dark
                ? AppCompatDelegate.MODE_NIGHT_NO
                : AppCompatDelegate.MODE_NIGHT_YES);
    }

    private boolean isDark() {
        return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    private void updateThemeMenuTitle() {
        MenuItem item = binding.toolbar.getMenu().findItem(R.id.action_theme);
        if (item != null) {
            item.setTitle(isDark() ? R.string.menu_theme_light : R.string.menu_theme_dark);
        }
    }

    @Override
    public void onSaveRequested(boolean includeGrid) {
        if (!viewModel.hasImage()) {
            snack(getString(R.string.choose_first));
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            pendingIncludeGrid = includeGrid;
            requestStorage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE);
            return;
        }
        performSave(includeGrid);
    }

    private void performSave(final boolean includeGrid) {
        final Bitmap base = viewModel.preview();
        if (base == null || saving || Boolean.TRUE.equals(viewModel.busy().getValue())) return;
        saving = true;
        updateBusyState();

        final GridSettings snapshot = viewModel.grid.copy();
        final String name = ImageStore.newFileName();

        new Thread(() -> {
            boolean ok;
            Bitmap rendered = null;
            try {
                rendered = ImageStore.render(base, snapshot, includeGrid);
                ImageStore.saveToGallery(MainActivity.this, rendered, name, snapshot);
                ok = true;
            } catch (Exception | OutOfMemoryError failure) {
                ok = false;
            } finally {
                if (rendered != null) rendered.recycle();
            }
            final boolean success = ok;
            runOnUiThread(() -> {
                saving = false;
                if (isFinishing() || isDestroyed()) return;
                updateBusyState();
                snack(getString(success ? R.string.save_done : R.string.save_failed));
            });
        }, "gridstudio-save").start();
    }

    private void shareImage() {
        final Bitmap base = viewModel.preview();
        if (base == null || saving || Boolean.TRUE.equals(viewModel.busy().getValue())) return;
        saving = true;
        updateBusyState();
        final GridSettings snapshot = viewModel.grid.copy();
        final String name = ImageStore.newFileName();

        new Thread(() -> {
            Uri uri = null;
            Bitmap rendered = null;
            try {
                rendered = ImageStore.render(base, snapshot, true);
                uri = ImageStore.shareToCache(MainActivity.this, rendered, name, snapshot);
            } catch (Exception | OutOfMemoryError ignored) {
                uri = null;
            } finally {
                if (rendered != null) rendered.recycle();
            }

            final Uri shareUri = uri;
            runOnUiThread(() -> {
                saving = false;
                if (isFinishing() || isDestroyed()) return;
                updateBusyState();
                if (shareUri == null) {
                    snack(getString(R.string.share_failed));
                    return;
                }
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("image/png");
                send.putExtra(Intent.EXTRA_STREAM, shareUri);
                send.setClipData(ClipData.newRawUri("Grid Studio image", shareUri));
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(Intent.createChooser(send, getString(R.string.share_chooser)));
            });
        }, "gridstudio-share").start();
    }

    private void snack(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
    }
}
