package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.satyammishra.gridstudio.R;
import com.satyammishra.gridstudio.databinding.ItemRecentBinding;
import com.satyammishra.gridstudio.io.PhotoLibrary;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Selectable thumbnails for the Recent images sheet. */
public final class RecentAdapter extends RecyclerView.Adapter<RecentAdapter.Holder> {

    public interface Listener {
        void onRecentSelected(File file);

        void onRecentLongPressed(File file);

        void onSelectionChanged(int selectedCount);
    }

    private static final ExecutorService THUMBS = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "gridstudio-thumbs");
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(48);

    private final List<File> files = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Listener listener;

    private boolean selectionMode;

    public RecentAdapter(Listener listener) {
        this.listener = listener;
        setHasStableIds(false);
    }

    public void submit(List<File> newFiles) {
        files.clear();
        if (newFiles != null) files.addAll(newFiles);

        Set<String> existing = new HashSet<>();
        for (File file : files) existing.add(file.getAbsolutePath());
        selected.retainAll(existing);

        notifyDataSetChanged();
    }

    public int size() {
        return files.size();
    }

    public void setSelectionMode(boolean enabled) {
        if (selectionMode == enabled) return;
        selectionMode = enabled;
        if (!enabled) selected.clear();
        notifyDataSetChanged();
    }

    public boolean isSelectionMode() {
        return selectionMode;
    }

    public boolean isSelected(File file) {
        return file != null && selected.contains(file.getAbsolutePath());
    }

    public void toggle(File file) {
        if (file == null) return;
        String path = file.getAbsolutePath();
        if (!selected.remove(path)) selected.add(path);
        int index = files.indexOf(file);
        if (index >= 0) {
            notifyItemChanged(index);
        } else {
            notifyDataSetChanged();
        }
    }

    public int selectedCount() {
        return selected.size();
    }

    public List<File> selectedFiles() {
        List<File> result = new ArrayList<>();
        for (File file : files) {
            if (selected.contains(file.getAbsolutePath())) result.add(file);
        }
        return result;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemRecentBinding binding = ItemRecentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);

        RecyclerView.LayoutParams params =
                (RecyclerView.LayoutParams) binding.getRoot().getLayoutParams();
        int margin = Ui.dp(parent.getContext(), 4);
        params.width = ViewGroup.LayoutParams.MATCH_PARENT;
        params.height = Ui.dp(parent.getContext(), 132);
        params.setMargins(margin, margin, margin, margin);
        binding.getRoot().setLayoutParams(params);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final File file = files.get(position);
        final ItemRecentBinding binding = holder.binding;
        final Context context = binding.getRoot().getContext();
        final boolean highlighted = selectionMode && selected.contains(file.getAbsolutePath());

        binding.recentCheck.setVisibility(highlighted ? android.view.View.VISIBLE
                : android.view.View.GONE);
        binding.recentThumb.setAlpha(selectionMode && !highlighted ? 0.72f : 1f);

        binding.getRoot().setStrokeWidth(Ui.dp(context, highlighted ? 2f : 1f));
        binding.getRoot().setStrokeColor(ContextCompat.getColor(context,
                highlighted ? R.color.md_primary : R.color.md_outline_variant));

        binding.getRoot().setContentDescription(context.getString(
                selectionMode ? R.string.cd_recent_select : R.string.cd_recent));

        binding.getRoot().setOnClickListener(view -> {
            if (listener == null) return;
            if (selectionMode) {
                toggle(file);
                listener.onSelectionChanged(selected.size());
            } else {
                listener.onRecentSelected(file);
            }
        });

        binding.getRoot().setOnLongClickListener(view -> {
            if (listener == null) return false;
            listener.onRecentLongPressed(file);
            return true;
        });

        final String key = file.getAbsolutePath();
        Bitmap cached = CACHE.get(key);
        if (cached != null) {
            binding.recentThumb.setImageBitmap(cached);
            return;
        }

        binding.recentThumb.setImageDrawable(null);
        binding.recentThumb.setTag(key);
        THUMBS.execute(() -> {
            Bitmap bitmap = PhotoLibrary.thumbnail(file, 420);
            if (bitmap == null) return;
            main.post(() -> {
                CACHE.put(key, bitmap);
                if (key.equals(binding.recentThumb.getTag())) {
                    binding.recentThumb.setImageBitmap(bitmap);
                }
            });
        });
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder) {
        holder.binding.recentThumb.setTag(null);
    }

    @Override
    public int getItemCount() {
        return files.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemRecentBinding binding;

        Holder(ItemRecentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
