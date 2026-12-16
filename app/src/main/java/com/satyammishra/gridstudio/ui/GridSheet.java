package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.SeekBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.color.MaterialColors;
import com.satyammishra.gridstudio.EditorViewModel;
import com.satyammishra.gridstudio.R;
import com.satyammishra.gridstudio.databinding.SheetGridBinding;
import com.satyammishra.gridstudio.model.GridSettings;

import java.util.Locale;

/** Live grid editor: every control updates the canvas immediately. */
public class GridSheet extends BottomSheetDialogFragment {

    private SheetGridBinding binding;
    private EditorViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetGridBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onStart() {
        super.onStart();
        Ui.expandSheet(this);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(EditorViewModel.class);
        Context context = requireContext();
        GridSettings grid = viewModel.grid;

        binding.switchShow.setChecked(grid.showGrid);
        binding.seekWeight.setProgress(clamp(Math.round((grid.strokeDp - 0.5f) / 0.25f),
                0, binding.seekWeight.getMax()));
        binding.switchNumbers.setChecked(grid.labels);
        binding.switchDiagonal.setChecked(grid.diagonal);
        binding.switchRadial.setChecked(grid.radial);
        updateWeightLabel();

        PaperControls.bind(binding.paper, context, grid,
                viewModel::notifyGridChanged,
                () -> viewModel.persistGrid(context));

        int[] presets = {
                context.getColor(R.color.grid_white),
                context.getColor(R.color.grid_black),
                context.getColor(R.color.grid_red),
                context.getColor(R.color.grid_amber),
                context.getColor(R.color.grid_green),
                context.getColor(R.color.grid_cyan),
                context.getColor(R.color.grid_blue),
                context.getColor(R.color.grid_violet),
                context.getColor(R.color.grid_pink),
                context.getColor(R.color.grid_grey)
        };

        SwatchAdapter swatches = new SwatchAdapter(presets, grid.color,
                MaterialColors.getColor(binding.getRoot(),
                        com.google.android.material.R.attr.colorOnSurface),
                MaterialColors.getColor(binding.getRoot(),
                        com.google.android.material.R.attr.colorOutlineVariant),
                color -> {
                    viewModel.grid.color = color;
                    commit();
                });
        binding.swatches.setLayoutManager(
                new LinearLayoutManager(context, RecyclerView.HORIZONTAL, false));
        binding.swatches.setAdapter(swatches);

        binding.switchShow.setOnCheckedChangeListener((button, checked) -> {
            viewModel.grid.showGrid = checked;
            commit();
        });
        binding.switchNumbers.setOnCheckedChangeListener((button, checked) -> {
            viewModel.grid.labels = checked;
            commit();
        });
        binding.switchDiagonal.setOnCheckedChangeListener((button, checked) -> {
            viewModel.grid.diagonal = checked;
            commit();
        });
        binding.switchRadial.setOnCheckedChangeListener((button, checked) -> {
            viewModel.grid.radial = checked;
            commit();
        });

        binding.seekWeight.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                viewModel.grid.strokeDp = 0.5f + progress * 0.25f;
                updateWeightLabel();
                live();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                commit();
            }
        });

        binding.btnGridDone.setOnClickListener(v -> {
            binding.paper.getRoot().clearFocus();
            dismiss();
        });
    }

    private void updateWeightLabel() {
        binding.labelWeight.setText(getString(R.string.grid_weight) + "  ·  "
                + String.format(Locale.US, "%.2f pt", viewModel.grid.strokeDp));
    }

    private void live() {
        viewModel.notifyGridChanged();
    }

    private void commit() {
        viewModel.persistGrid(requireContext());
    }

    private static int clamp(int value, int min, int max) {
        return value < min ? min : (value > max ? max : value);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
