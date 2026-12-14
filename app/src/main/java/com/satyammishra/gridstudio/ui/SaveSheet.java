package com.satyammishra.gridstudio.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.satyammishra.gridstudio.databinding.SheetSaveBinding;

/** Export options. The actual saving is performed by the activity. */
public class SaveSheet extends BottomSheetDialogFragment {

    public interface Host {
        void onSaveRequested(boolean includeGrid);
    }

    private SheetSaveBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetSaveBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.btnSaveConfirm.setOnClickListener(v -> {
            boolean includeGrid = binding.switchIncludeGrid.isChecked();
            if (requireActivity() instanceof Host) {
                ((Host) requireActivity()).onSaveRequested(includeGrid);
            }
            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
