package com.satyammishra.gridstudio.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.satyammishra.gridstudio.databinding.ItemPaletteBinding;
import com.satyammishra.gridstudio.imaging.PaletteEngine;
import com.satyammishra.gridstudio.io.ImageStore;

import java.util.List;
import java.util.Locale;

/** Two-column list of colours sampled from the photo. */
public class PaletteAdapter extends RecyclerView.Adapter<PaletteAdapter.Holder> {

    public interface OnPalettePicked {
        void onPalettePicked(int color);
    }

    private final List<PaletteEngine.Swatch> swatches;
    private final OnPalettePicked listener;

    public PaletteAdapter(List<PaletteEngine.Swatch> swatches, OnPalettePicked listener) {
        this.swatches = swatches;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemPaletteBinding binding = ItemPaletteBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Holder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        PaletteEngine.Swatch swatch = swatches.get(position);
        Context context = holder.itemView.getContext();

        holder.binding.paletteDot.setBackground(Ui.circle(swatch.color, 0, 0));
        holder.binding.paletteHex.setText(ImageStore.hex(swatch.color));
        holder.binding.paletteShare.setText(String.format(Locale.US, "%d%%",
                Math.round(swatch.fraction * 100f)));
        holder.binding.getRoot().setOnClickListener(
                v -> listener.onPalettePicked(swatch.color));
    }

    @Override
    public int getItemCount() {
        return swatches.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ItemPaletteBinding binding;

        Holder(ItemPaletteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
