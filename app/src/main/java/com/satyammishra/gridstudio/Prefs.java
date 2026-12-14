package com.satyammishra.gridstudio;

import android.content.Context;
import android.content.SharedPreferences;

import com.satyammishra.gridstudio.model.GridSettings;
import com.satyammishra.gridstudio.model.PaperSpec;

/** Persists the handful of preferences the app needs. Nothing else is stored. */
public final class Prefs {

    public static final int THEME_SYSTEM = -1;
    public static final int THEME_LIGHT = 0;
    public static final int THEME_DARK = 1;

    private static final String FILE = "gridstudio";
    private static final String K_THEME = "theme_mode";
    private static final String K_CELL = "cell_mm";
    private static final String K_PAPER = "paper_size";
    private static final String K_LANDSCAPE = "paper_landscape";
    private static final String K_CUSTOM_W = "paper_custom_w";
    private static final String K_CUSTOM_H = "paper_custom_h";
    private static final String K_COLOR = "grid_color";
    private static final String K_STROKE = "grid_stroke";
    private static final String K_LABELS = "grid_labels";
    private static final String K_DIAGONAL = "grid_diagonal";
    private static final String K_RADIAL = "grid_radial";
    private static final String K_SHOW = "grid_show";
    private static final String K_EFFECT = "effect_index";
    private static final String K_STRENGTH = "effect_strength";
    private static final String K_LAST_PHOTO = "last_photo_path";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static int themeMode(Context context) {
        return prefs(context).getInt(K_THEME, THEME_SYSTEM);
    }

    public static void setThemeMode(Context context, int mode) {
        prefs(context).edit().putInt(K_THEME, mode).apply();
    }

    public static void saveGrid(Context context, GridSettings grid) {
        prefs(context).edit()
                .putFloat(K_CELL, grid.cellMm)
                .putInt(K_PAPER, grid.paper.size)
                .putBoolean(K_LANDSCAPE, grid.paper.landscape)
                .putFloat(K_CUSTOM_W, grid.paper.customWidthMm)
                .putFloat(K_CUSTOM_H, grid.paper.customHeightMm)
                .putInt(K_COLOR, grid.color)
                .putFloat(K_STROKE, grid.strokeDp)
                .putBoolean(K_LABELS, grid.labels)
                .putBoolean(K_DIAGONAL, grid.diagonal)
                .putBoolean(K_RADIAL, grid.radial)
                .putBoolean(K_SHOW, grid.showGrid)
                .apply();
    }

    public static GridSettings loadGrid(Context context) {
        SharedPreferences p = prefs(context);
        GridSettings grid = new GridSettings();
        grid.cellMm = GridSettings.clampCell(p.getFloat(K_CELL, GridSettings.DEFAULT_CELL_MM));
        grid.paper.size = PaperSpec.clampIndex(p.getInt(K_PAPER, grid.paper.size));
        grid.paper.landscape = p.getBoolean(K_LANDSCAPE, grid.paper.landscape);
        grid.paper.customWidthMm = PaperSpec.clampedCustom(
                p.getFloat(K_CUSTOM_W, grid.paper.customWidthMm));
        grid.paper.customHeightMm = PaperSpec.clampedCustom(
                p.getFloat(K_CUSTOM_H, grid.paper.customHeightMm));
        grid.color = p.getInt(K_COLOR, grid.color);
        grid.strokeDp = p.getFloat(K_STROKE, grid.strokeDp);
        grid.labels = p.getBoolean(K_LABELS, grid.labels);
        grid.diagonal = p.getBoolean(K_DIAGONAL, grid.diagonal);
        grid.radial = p.getBoolean(K_RADIAL, grid.radial);
        grid.showGrid = p.getBoolean(K_SHOW, grid.showGrid);
        return grid;
    }

    public static int effect(Context context) {
        return prefs(context).getInt(K_EFFECT, 0);
    }

    public static int strength(Context context) {
        return prefs(context).getInt(K_STRENGTH, 100);
    }

    public static void saveEffect(Context context, int index, int strength) {
        prefs(context).edit()
                .putInt(K_EFFECT, index)
                .putInt(K_STRENGTH, strength)
                .apply();
    }

    /** Path of the photo to reopen on the next launch, or null. */
    public static String lastPhoto(Context context) {
        return prefs(context).getString(K_LAST_PHOTO, null);
    }

    public static void setLastPhoto(Context context, String path) {
        prefs(context).edit().putString(K_LAST_PHOTO, path).apply();
    }

    public static void clearLastPhoto(Context context) {
        prefs(context).edit().remove(K_LAST_PHOTO).apply();
    }
}
