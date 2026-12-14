package com.satyammishra.gridstudio.model;

/**
 * Everything the page and grid need in order to draw themselves. A single
 * instance is shared by the canvas, the export renderer, the paper picker and
 * the grid sheet, so the preview always matches the saved image.
 *
 * <p>Cells are square in millimetres: the count is derived from the paper
 * size, which is what makes the printed reference usable with a ruler.
 */
public class GridSettings {

    public static final float MIN_CELL_MM = 10f;
    public static final float MAX_CELL_MM = 50f;
    public static final float DEFAULT_CELL_MM = 15f;

    public PaperSpec paper = new PaperSpec();

    public boolean showGrid = true;
    public float cellMm = DEFAULT_CELL_MM;
    public int color = 0xFFFFFFFF;
    public float strokeDp = 1.5f;
    public boolean labels = true;
    public boolean diagonal = false;
    public boolean radial = false;

    /** Columns that fit across the sheet at the current cell size. */
    public int columns() {
        int cols = Math.round(paper.widthMm() / Math.max(1f, cellMm));
        return Math.max(2, Math.min(200, cols));
    }

    /** Rows that fit down the sheet at the current cell size. */
    public int rows() {
        int rows = Math.round(paper.heightMm() / Math.max(1f, cellMm));
        return Math.max(2, Math.min(300, rows));
    }

    /** True cell width after rounding to a whole number of columns. */
    public float cellWidthMm() {
        return paper.widthMm() / columns();
    }

    /** True cell height after rounding to a whole number of rows. */
    public float cellHeightMm() {
        return paper.heightMm() / rows();
    }

    public GridSettings copy() {
        GridSettings s = new GridSettings();
        s.set(this);
        return s;
    }

    public void set(GridSettings other) {
        paper.set(other.paper);
        showGrid = other.showGrid;
        cellMm = clampCell(other.cellMm);
        color = other.color;
        strokeDp = other.strokeDp;
        labels = other.labels;
        diagonal = other.diagonal;
        radial = other.radial;
    }

    public static float clampCell(float mm) {
        if (Float.isNaN(mm)) return DEFAULT_CELL_MM;
        return Math.max(MIN_CELL_MM, Math.min(MAX_CELL_MM, mm));
    }
}
