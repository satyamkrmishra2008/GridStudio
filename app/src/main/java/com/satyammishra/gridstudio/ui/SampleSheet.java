package com.satyammishra.gridstudio.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.color.MaterialColors;
import com.satyammishra.gridstudio.EditorViewModel;
import com.satyammishra.gridstudio.R;
import com.satyammishra.gridstudio.databinding.SheetSampleBinding;
import com.satyammishra.gridstudio.io.ImageStore;

/** Shows a colour sampled from the photo and offers to use or copy it. */
public class SampleSheet extends BottomSheetDialogFragment {

    private static final String ARG_COLOR = "arg_color";

    public static SampleSheet newInstance(int color) {
        Bundle args = new Bundle();
        args.putInt(ARG_COLOR, color);
        SampleSheet sheet = new SampleSheet();
        sheet.setArguments(args);
        return sheet;
    }

    private SheetSampleBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetSampleBinding.inflate(inflater, container, false);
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
        final Context context = requireContext();
        final int color = requireArguments().getInt(ARG_COLOR, 0xFFFFFFFF);
        final String hex = ImageStore.hex(color);

        binding.sampleSwatch.setBackground(Ui.circle(color,
                MaterialColors.getColor(binding.getRoot(),
                        com.google.android.material.R.attr.colorOutlineVariant),
                Ui.dp(context, 1f)));
        binding.sampleHex.setText(hex);

        final EditorViewModel viewModel =
                new ViewModelProvider(requireActivity()).get(EditorViewModel.class);

        binding.btnSampleUse.setOnClickListener(v -> {
            viewModel.grid.color = color;
            viewModel.persistGrid(context);
            Toast.makeText(context, context.getString(R.string.palette_used, hex),
                    Toast.LENGTH_SHORT).show();
            dismiss();
        });

        binding.btnSampleCopy.setOnClickListener(v -> {
            ClipboardManager clipboard =
                    (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Grid colour", hex));
            }
            Toast.makeText(context, context.getString(R.string.sample_copied, hex),
                    Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
