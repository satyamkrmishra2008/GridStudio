package com.satyammishra.gridstudio.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.satyammishra.gridstudio.databinding.SheetInfoBinding;

/** Simple title + body sheet used by About and Privacy. */
public class InfoSheet extends BottomSheetDialogFragment {

    private static final String ARG_TITLE = "arg_title";
    private static final String ARG_BODY = "arg_body";

    public static InfoSheet newInstance(int titleRes, int bodyRes) {
        Bundle args = new Bundle();
        args.putInt(ARG_TITLE, titleRes);
        args.putInt(ARG_BODY, bodyRes);
        InfoSheet sheet = new InfoSheet();
        sheet.setArguments(args);
        return sheet;
    }

    private SheetInfoBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetInfoBinding.inflate(inflater, container, false);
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
        Bundle args = requireArguments();
        binding.infoTitle.setText(args.getInt(ARG_TITLE));
        binding.infoBody.setText(args.getInt(ARG_BODY));
        binding.btnInfoClose.setOnClickListener(v -> dismiss());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
