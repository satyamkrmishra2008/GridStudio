package com.satyammishra.gridstudio;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.snackbar.Snackbar;
import com.satyammishra.gridstudio.databinding.ActivityCropBinding;
import com.satyammishra.gridstudio.io.ImageStore;

/**
 * The portion picker that runs after a photo is chosen or captured.
 *
 * <p>The frame is a fixed size and aspect taken from the sheet's drawing area.
 * The artist drags that frame over the photo, or pinches to zoom/pan the photo
 * underneath it, so the selected portion maps onto the sheet exactly instead of
 * losing the edges to an automatic centre crop.
 */
public class CropActivity extends AppCompatActivity {

    public static final String EXTRA_URI = "crop.source";
    public static final String EXTRA_ASPECT = "crop.aspect";
    public static final String EXTRA_SUMMARY = "crop.summary";
    public static final String EXTRA_RESULT = "crop.result";

    private ActivityCropBinding binding;
    private Bitmap source;
    private boolean saving;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCropBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        EdgeToEdge.enable(this);
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.content.setPadding(0, bars.top, 0, bars.bottom);
            return windowInsets;
        });

        // Crops from earlier sessions are no longer needed.
        ImageStore.clearCrops(this);

        binding.toolbar.setNavigationOnClickListener(v -> finish());
        binding.btnCancel.setOnClickListener(v -> finish());
        binding.btnDone.setOnClickListener(v -> saveCrop());

        String summary = getIntent().getStringExtra(EXTRA_SUMMARY);
        binding.cropSummary.setText(summary == null ? "" : summary);
        binding.cropSummary.setVisibility(
                summary == null || summary.isEmpty() ? View.GONE : View.VISIBLE);

        binding.cropView.setAspect(getIntent().getFloatExtra(EXTRA_ASPECT, 1f));
        binding.cropView.setOnCropChangedListener(fraction ->
                binding.cropFraction.setText(getString(R.string.crop_fraction,
                        Math.max(1, Math.round(fraction * 100f)))));

        String raw = getIntent().getStringExtra(EXTRA_URI);
        if (raw == null || raw.isEmpty()) {
            snack(getString(R.string.crop_open_failed));
            finish();
            return;
        }
        load(Uri.parse(raw));
    }

    private void load(Uri uri) {
        binding.busy.setVisibility(View.VISIBLE);
        binding.btnDone.setEnabled(false);
        binding.cropView.setBitmap(null);

        new Thread(() -> {
            Bitmap decoded = null;
            try {
                decoded = ImageStore.decode(getApplicationContext(), uri,
                        EditorViewModel.MAX_DIMENSION);
            } catch (Exception | OutOfMemoryError ignored) {
                decoded = null;
            }

            final Bitmap result = decoded;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                binding.busy.setVisibility(View.GONE);
                if (result == null) {
                    snack(getString(R.string.crop_open_failed));
                    finish();
                    return;
                }
                source = result;
                binding.cropView.setBitmap(result);
                binding.btnDone.setEnabled(true);
            });
        }, "gridstudio-crop-decode").start();
    }

    private void saveCrop() {
        if (source == null || saving) return;
        saving = true;
        binding.btnDone.setEnabled(false);
        binding.busy.setVisibility(View.VISIBLE);

        final Bitmap cropped = binding.cropView.cropBitmap();
        if (cropped == null) {
            saving = false;
            binding.btnDone.setEnabled(true);
            binding.busy.setVisibility(View.GONE);
            snack(getString(R.string.crop_failed));
            return;
        }

        new Thread(() -> {
            Uri saved = null;
            try {
                saved = ImageStore.saveCrop(getApplicationContext(), cropped);
            } catch (Exception | OutOfMemoryError ignored) {
                saved = null;
            } finally {
                // A full-frame crop can be the bitmap still displayed by CropView.
                if (cropped != source) cropped.recycle();
            }

            final Uri result = saved;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                binding.busy.setVisibility(View.GONE);
                if (result == null) {
                    saving = false;
                    binding.btnDone.setEnabled(true);
                    snack(getString(R.string.crop_failed));
                    return;
                }
                Intent data = new Intent();
                data.putExtra(EXTRA_RESULT, result.toString());
                setResult(Activity.RESULT_OK, data);
                finish();
            });
        }, "gridstudio-crop-save").start();
    }

    private void snack(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
        source = null;
    }
}
