package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.satyammishra.gridstudio.EditorViewModel;
import com.satyammishra.gridstudio.R;
import com.satyammishra.gridstudio.databinding.SheetPaletteBinding;
import com.satyammishra.gridstudio.imaging.PaletteEngine;
import com.satyammishra.gridstudio.io.ImageStore;

import java.util.List;

/** Dominant colours extracted from the current photo. */
public class PaletteSheet extends BottomSheetDialogFragment {

    private SheetPaletteBinding binding;
    private EditorViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetPaletteBinding.inflate(inflater, container, false);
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
        final Context context = requireContext();

        final Bitmap bitmap = viewModel.preview();
        if (bitmap == null) {
            binding.paletteEmpty.setVisibility(View.VISIBLE);
            binding.paletteList.setVisibility(View.GONE);
            return;
        }

        // Allow space for a swatch, a seven-character hex code and a percentage.
        GridLayoutManager layout = new GridLayoutManager(context, 1);
        binding.paletteList.setLayoutManager(layout);
        binding.paletteList.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            float fontScale = v.getResources().getConfiguration().fontScale;
            float cardDp = 80f + 112f * Math.max(1f, fontScale);
            int columns = r - l >= 2 * cardDp * v.getResources().getDisplayMetrics().density ? 2 : 1;
            if (layout.getSpanCount() != columns) layout.setSpanCount(columns);
        });

        final SheetPaletteBinding current = binding;
        Thread worker = new Thread(() -> {
            final List<PaletteEngine.Swatch> swatches = PaletteEngine.extract(bitmap, 6);
            androidx.core.content.ContextCompat.getMainExecutor(context).execute(() -> {
                if (binding != current || !isAdded()) return;
                binding.paletteList.setAdapter(new PaletteAdapter(swatches, color -> {
                    viewModel.grid.color = color;
                    viewModel.persistGrid(requireContext());
                    Toast.makeText(requireContext(),
                            getString(R.string.palette_used, ImageStore.hex(color)),
                            Toast.LENGTH_SHORT).show();
                    dismiss();
                }));
            });
        }, "gridstudio-palette");
        worker.start();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
