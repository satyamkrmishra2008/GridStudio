package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.satyammishra.gridstudio.Prefs;
import com.satyammishra.gridstudio.R;
import com.satyammishra.gridstudio.databinding.SheetRecentsBinding;
import com.satyammishra.gridstudio.io.PhotoLibrary;

import java.io.File;
import java.util.List;

/** Grid of photos kept in the app's private recents folder. */
public class RecentsSheet extends BottomSheetDialogFragment {

    public interface Host {
        void onRecentSelected(File file);
    }

    private SheetRecentsBinding binding;
    private RecentAdapter adapter;

    @Nullable
    private Host host;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof Host) host = (Host) context;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetRecentsBinding.inflate(inflater, container, false);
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

        adapter = new RecentAdapter(new RecentAdapter.Listener() {
            @Override
            public void onRecentSelected(File file) {
                openPhoto(file);
            }

            @Override
            public void onRecentLongPressed(File file) {
                selectFromLongPress(file);
            }

            @Override
            public void onSelectionChanged(int selectedCount) {
                updateSelectionUi();
            }
        });

        binding.recentGrid.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        binding.recentGrid.setAdapter(adapter);

        binding.btnRecentsSelect.setOnClickListener(v ->
                setSelectionMode(!adapter.isSelectionMode()));
        binding.btnDeleteSelected.setOnClickListener(v -> confirmDeleteSelected());
        binding.btnClearAllRecents.setOnClickListener(v -> confirmClear());
        binding.btnRecentsDone.setOnClickListener(v -> dismiss());

        refresh();
    }

    private void refresh() {
        if (binding == null) return;
        List<File> files = PhotoLibrary.list(requireContext());
        adapter.submit(files);

        boolean empty = files.isEmpty();
        binding.recentEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.recentGrid.setVisibility(empty ? View.GONE : View.VISIBLE);

        binding.btnClearAllRecents.setEnabled(!empty);
        binding.btnClearAllRecents.setAlpha(empty ? 0.45f : 1f);
        binding.btnRecentsSelect.setEnabled(!empty);
        binding.btnRecentsSelect.setAlpha(empty ? 0.45f : 1f);

        if (empty && adapter.isSelectionMode()) {
            adapter.setSelectionMode(false);
        }
        updateSelectionUi();
    }

    private void setSelectionMode(boolean enabled) {
        if (adapter == null) return;
        adapter.setSelectionMode(enabled);
        updateSelectionUi();
    }

    private void selectFromLongPress(File file) {
        if (adapter == null) return;
        if (!adapter.isSelectionMode()) {
            adapter.setSelectionMode(true);
        }
        if (!adapter.isSelected(file)) {
            adapter.toggle(file);
        }
        updateSelectionUi();
    }

    private void updateSelectionUi() {
        if (binding == null || adapter == null) return;

        boolean selecting = adapter.isSelectionMode();
        int count = adapter.selectedCount();

        binding.btnRecentsSelect.setText(
                selecting ? R.string.recent_cancel : R.string.recent_select);
        binding.btnDeleteSelected.setVisibility(selecting ? View.VISIBLE : View.GONE);
        binding.btnDeleteSelected.setText(getString(R.string.recent_delete, count));
        binding.btnDeleteSelected.setEnabled(count > 0);
        binding.btnDeleteSelected.setAlpha(count > 0 ? 1f : 0.45f);
        binding.recentSubtitle.setText(
                selecting ? R.string.recent_selection_hint : R.string.recent_subtitle);
    }

    private void openPhoto(File file) {
        if (file == null || !file.exists()) {
            snack(getString(R.string.recent_open_failed));
            refresh();
            return;
        }
        if (host != null) {
            host.onRecentSelected(file);
            dismiss();
        }
    }

    private void confirmDeleteSelected() {
        if (adapter == null) return;
        final int count = adapter.selectedCount();
        if (count == 0) return;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.recent_delete_title)
                .setMessage(getResources().getQuantityString(
                        R.plurals.recent_delete_body, count, count))
                .setNegativeButton(R.string.recent_cancel, null)
                .setPositiveButton(R.string.recent_delete_confirm,
                        (dialog, which) -> deleteSelected())
                .show();
    }

    private void deleteSelected() {
        if (adapter == null || binding == null) return;

        List<File> targets = adapter.selectedFiles();
        if (targets.isEmpty()) return;

        String lastPhoto = Prefs.lastPhoto(requireContext());
        int deleted = 0;

        for (File file : targets) {
            String path = file.getAbsolutePath();
            if (!PhotoLibrary.delete(requireContext(), file)) continue;

            deleted++;
            if (path.equals(lastPhoto)) {
                // The app must not try to restore a photo that no longer exists.
                Prefs.clearLastPhoto(requireContext());
                lastPhoto = null;
            }
        }

        setSelectionMode(false);
        refresh();

        if (deleted > 0) {
            snack(getResources().getQuantityString(
                    R.plurals.recent_deleted, deleted, deleted));
        }
        if (deleted < targets.size()) {
            snack(getString(R.string.recent_delete_failed));
        }
    }

    private void confirmClear() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.recent_clear_title)
                .setMessage(R.string.recent_clear_body)
                .setNegativeButton(R.string.recent_cancel, null)
                .setPositiveButton(R.string.recent_clear_confirm, (dialog, which) -> {
                    PhotoLibrary.clear(requireContext());
                    Prefs.clearLastPhoto(requireContext());
                    setSelectionMode(false);
                    refresh();
                    snack(getString(R.string.recent_cleared));
                })
                .show();
    }

    private void snack(String message) {
        if (binding != null) {
            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
