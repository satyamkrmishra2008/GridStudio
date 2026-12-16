package com.satyammishra.gridstudio.ui;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.satyammishra.gridstudio.databinding.ItemEffectBinding;

/** Horizontal effect picker with live thumbnails of the current photo. */
public class EffectAdapter extends RecyclerView.Adapter<EffectAdapter.Holder> {

    public interface OnEffectPicked {
        void onEffectPicked(int index);
    }

    private final Bitmap[] thumbs;
    private final String[] names;
    private final int selectedStroke;
    private final int normalStroke;
    private final int selectedWidthPx;
    private final int normalWidthPx;
    private final OnEffectPicked listener;
    private int selected;

    public EffectAdapter(Bitmap[] thumbs, String[] names, int selected,
                         int selectedStroke, int normalStroke,
                         int selectedWidthPx, int normalWidthPx,
                         OnEffectPicked listener) {
        this.thumbs = thumbs;
        this.names = names;
        this.selected = selected;
        this.selectedStroke = selectedStroke;
        this.normalStroke = normalStroke;
        this.selectedWidthPx = selectedWidthPx;
        this.normalWidthPx = normalWidthPx;
        this.listener = listener;
    }

    public void setSelected(int index) {
        if (index < 0 || index >= thumbs.length || index == selected) return;
        int old = selected;
        selected = index;
        if (old >= 0 && old < thumbs.length) notifyItemChanged(old);
        notifyItemChanged(index);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemEffectBinding binding = ItemEffectBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.binding.effectThumb.setImageBitmap(thumbs[position]);
        holder.binding.effectName.setText(names[position]);

        boolean isSelected = position == selected;
        holder.binding.effectCard.setStrokeColor(isSelected ? selectedStroke : normalStroke);
        holder.binding.effectCard.setStrokeWidth(isSelected ? selectedWidthPx : normalWidthPx);

        holder.itemView.setOnClickListener(v -> {
            int current = holder.getBindingAdapterPosition();
            if (current == RecyclerView.NO_POSITION || current == selected) return;
            setSelected(current);
            listener.onEffectPicked(current);
        });
    }

    @Override
    public int getItemCount() {
        return thumbs.length;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemEffectBinding binding;

        Holder(ItemEffectBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
