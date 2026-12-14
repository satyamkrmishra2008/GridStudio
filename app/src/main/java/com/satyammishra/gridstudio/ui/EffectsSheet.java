package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.graphics.Bitmap;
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
import com.satyammishra.gridstudio.databinding.SheetEffectsBinding;
import com.satyammishra.gridstudio.imaging.EffectsEngine;

/** Effect picker with live thumbnails and a strength blend. */
public class EffectsSheet extends BottomSheetDialogFragment {

    private SheetEffectsBinding binding;
    private EditorViewModel viewModel;
    private int selectedIndex;
    private int strength;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetEffectsBinding.inflate(inflater, container, false);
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

        selectedIndex = viewModel.effectIndex();
        strength = viewModel.effectStrength();
        binding.seekStrength.setProgress(strength);
        updateStrengthLabel();

        Bitmap source = viewModel.source();
        if (source == null) {
            binding.effectList.setVisibility(View.GONE);
            binding.seekStrength.setEnabled(false);
        } else {
            int thumbWidth = Math.min(160, source.getWidth());
            int thumbHeight = Math.max(1,
                    Math.round(thumbWidth * source.getHeight() / (float) source.getWidth()));
            Bitmap small = Bitmap.createScaledBitmap(source, thumbWidth, thumbHeight, true);

            Bitmap[] thumbs = new Bitmap[EffectsEngine.COUNT];
            for (int i = 0; i < EffectsEngine.COUNT; i++) {
                Bitmap processed = EffectsEngine.apply(small, i, 100);
                thumbs[i] = processed != null ? processed : small;
            }

            String[] names = getResources().getStringArray(R.array.effect_names);
            EffectAdapter adapter = new EffectAdapter(thumbs, names, selectedIndex,
                    MaterialColors.getColor(binding.getRoot(),
                            com.google.android.material.R.attr.colorPrimary),
                    MaterialColors.getColor(binding.getRoot(),
                            com.google.android.material.R.attr.colorOutlineVariant),
                    Ui.dp(context, 2f), Ui.dp(context, 1f),
                    index -> {
                        selectedIndex = index;
                        viewModel.setEffect(requireContext(), index, strength);
                    });

            binding.effectList.setLayoutManager(
                    new LinearLayoutManager(context, RecyclerView.HORIZONTAL, false));
            binding.effectList.setAdapter(adapter);
            binding.effectList.scrollToPosition(selectedIndex);
        }

        binding.seekStrength.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) return;
                strength = progress;
                updateStrengthLabel();
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (viewModel.hasImage()) {
                    viewModel.setEffect(requireContext(), selectedIndex, strength);
                }
            }
        });

        binding.btnEffectDone.setOnClickListener(v -> dismiss());
    }

    private void updateStrengthLabel() {
        binding.labelStrength.setText(getString(R.string.effect_strength) + "  ·  " + strength + "%");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
