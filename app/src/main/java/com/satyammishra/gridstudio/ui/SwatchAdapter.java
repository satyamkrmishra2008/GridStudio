package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.satyammishra.gridstudio.R;
import com.satyammishra.gridstudio.databinding.ItemSwatchBinding;
import com.satyammishra.gridstudio.io.ImageStore;

/** Colour chips used by the grid settings sheet. */
public class SwatchAdapter extends RecyclerView.Adapter<SwatchAdapter.Holder> {

    public interface OnSwatchSelected {
        void onSwatchSelected(int color);
    }

    private final int[] colors;
    private final int ringColor;
    private final int borderColor;
    private final OnSwatchSelected listener;
    private int selected;

    public SwatchAdapter(int[] colors, int selected, int ringColor, int borderColor,
                         OnSwatchSelected listener) {
        this.colors = colors;
        this.selected = selected;
        this.ringColor = ringColor;
        this.borderColor = borderColor;
        this.listener = listener;
    }

    public void setSelected(int color) {
        this.selected = color;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSwatchBinding binding = ItemSwatchBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final int color = colors[position];
        Context context = holder.itemView.getContext();
        boolean isSelected = color == selected;

        GradientDrawable background = Ui.circle(color,
                isSelected ? ringColor : borderColor,
                Ui.dp(context, isSelected ? 3f : 1f));
        holder.binding.swatchDot.setBackground(background);

        holder.itemView.setContentDescription(
                context.getString(R.string.cd_swatch) + " " + ImageStore.hex(color));
        holder.itemView.setOnClickListener(v -> {
            selected = color;
            notifyDataSetChanged();
            listener.onSwatchSelected(color);
        });
    }

    @Override
    public int getItemCount() {
        return colors.length;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemSwatchBinding binding;

        Holder(ItemSwatchBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
