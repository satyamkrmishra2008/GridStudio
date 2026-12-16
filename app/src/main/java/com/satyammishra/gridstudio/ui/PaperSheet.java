package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.satyammishra.gridstudio.EditorViewModel;
import com.satyammishra.gridstudio.databinding.SheetPaperBinding;

/**
 * Paper-first opening flow: choose the sheet, orientation and cell size, then
 * pick the photo that will be printed on it.
 */
public class PaperSheet extends BottomSheetDialogFragment {

    public interface Host {
        void onChoosePhoto();

        void onTakePhoto();
    }

    private SheetPaperBinding binding;
    private EditorViewModel viewModel;

    @Nullable
    private Host host;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (getActivity() instanceof Host) {
            host = (Host) getActivity();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetPaperBinding.inflate(inflater, container, false);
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

        PaperControls.bind(binding.paper, requireContext(), viewModel.grid,
                viewModel::notifyGridChanged,
                () -> viewModel.persistGrid(requireContext()));

        binding.btnChoosePhoto.setOnClickListener(v -> {
            binding.paper.getRoot().clearFocus();
            dismiss();
            if (host != null) host.onChoosePhoto();
        });
        binding.btnUseCamera.setOnClickListener(v -> {
            binding.paper.getRoot().clearFocus();
            dismiss();
            if (host != null) host.onTakePhoto();
        });
        binding.btnPaperDone.setOnClickListener(v -> {
            binding.paper.getRoot().clearFocus();
            dismiss();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
