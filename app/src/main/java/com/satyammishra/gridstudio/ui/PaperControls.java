package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.SeekBar;

import com.satyammishra.gridstudio.R;
import com.satyammishra.gridstudio.databinding.PaperControlsBinding;
import com.satyammishra.gridstudio.model.GridSettings;
import com.satyammishra.gridstudio.model.PaperSpec;

import java.util.Locale;

/**
 * Wires the paper settings block that is shared by the "Paper &amp; photo"
 * sheet and the Grid sheet. Keeps cell size, orientation and paper size in
 * millimetres, and reports the derived cell count live.
 */
public final class PaperControls {

    private PaperControls() {
    }

    public static void bind(PaperControlsBinding ui, Context context, GridSettings grid,
                            Runnable onChange, Runnable onCommit) {
        ui.dropdownPaper.setSimpleItems(R.array.paper_sizes);
        ui.dropdownPaper.setText(grid.paper.sizeName(), false);

        ui.customWidth.setText(formatMm(grid.paper.customWidthMm));
        ui.customHeight.setText(formatMm(grid.paper.customHeightMm));

        boolean landscape = grid.paper.landscape;
        ui.toggleOrientation.check(landscape ? R.id.btnLandscape : R.id.btnPortrait);

        ui.seekCell.setProgress(cellToProgress(grid.cellMm));

        ui.toggleOrientation.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            boolean next = checkedId == R.id.btnLandscape;
            if (grid.paper.landscape == next) return;
            grid.paper.landscape = next;
            refresh(ui, context, grid);
            onChange.run();
            onCommit.run();
        });

        ui.dropdownPaper.setOnItemClickListener((parent, view, position, id) -> {
            grid.paper.size = PaperSpec.clampIndex(position);
            refresh(ui, context, grid);
            onChange.run();
            onCommit.run();
        });

        View.OnFocusChangeListener customFocus = (view, hasFocus) -> {
            if (!hasFocus) applyCustom(ui, grid, onChange, onCommit);
        };
        ui.customWidth.setOnFocusChangeListener(customFocus);
        ui.customHeight.setOnFocusChangeListener(customFocus);
        ui.customWidth.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                applyCustom(ui, grid, onChange, onCommit);
                view.clearFocus();
                return true;
            }
            return false;
        });
        ui.customHeight.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                applyCustom(ui, grid, onChange, onCommit);
                view.clearFocus();
                return true;
            }
            return false;
        });

        ui.seekCell.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                grid.cellMm = GridSettings.clampCell(
                        GridSettings.MIN_CELL_MM + progress * 0.5f);
                refresh(ui, context, grid);
                onChange.run();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                onCommit.run();
            }
        });

        refresh(ui, context, grid);
    }

    public static void refresh(PaperControlsBinding ui, Context context, GridSettings grid) {
        ui.customRow.setVisibility(grid.paper.isCustom() ? View.VISIBLE : View.GONE);

        ui.labelCell.setText(String.format(Locale.US, "%s  ·  %.1f mm",
                context.getString(R.string.paper_cell), grid.cellMm));

        ui.labelSummary.setText(context.getString(R.string.paper_summary,
                grid.paper.sizeName(),
                context.getString(grid.paper.landscape
                        ? R.string.paper_landscape_word : R.string.paper_portrait_word),
                grid.columns(),
                grid.rows(), grid.cellWidthMm(), grid.cellHeightMm()));
    }

    private static void applyCustom(PaperControlsBinding ui, GridSettings grid,
                                    Runnable onChange, Runnable onCommit) {
        float width = parse(ui.customWidth.getText() == null ? null
                : ui.customWidth.getText().toString(), grid.paper.customWidthMm);
        float height = parse(ui.customHeight.getText() == null ? null
                : ui.customHeight.getText().toString(), grid.paper.customHeightMm);

        width = PaperSpec.clampedCustom(width);
        height = PaperSpec.clampedCustom(height);

        boolean changed = width != grid.paper.customWidthMm || height != grid.paper.customHeightMm;
        grid.paper.customWidthMm = width;
        grid.paper.customHeightMm = height;

        // Normalise the text so the clamp is visible to the artist.
        String w = formatMm(width);
        String h = formatMm(height);
        if (!w.equals(ui.customWidth.getText() == null ? "" : ui.customWidth.getText().toString())) {
            ui.customWidth.setText(w);
        }
        if (!h.equals(ui.customHeight.getText() == null ? "" : ui.customHeight.getText().toString())) {
            ui.customHeight.setText(h);
        }

        if (changed && grid.paper.isCustom()) {
            onChange.run();
            onCommit.run();
        }
    }

    private static float parse(String text, float fallback) {
        if (text == null) return fallback;
        try {
            return Math.round(100f * Float.parseFloat(text.trim().replace(',', '.'))) / 100f;
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String formatMm(float value) {
        return java.math.BigDecimal.valueOf(Math.round(value * 100f), 2)
                .stripTrailingZeros().toPlainString();
    }

    private static int cellToProgress(float cellMm) {
        int progress = Math.round((GridSettings.clampCell(cellMm) - GridSettings.MIN_CELL_MM) / 0.5f);
        return Math.max(0, Math.min(80, progress));
    }
}
