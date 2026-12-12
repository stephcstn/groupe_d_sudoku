package fr.univpoitiers.app.view.grid;

import java.util.Objects;
import java.util.function.BiConsumer;
import javafx.geometry.Pos;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;

/**
 * Displays a Sudoku grid by creating a view for each cell.
 *
 * <p>The view handles the selection of a cell on click and the cross highlight (row,
 * column and block of the selected cell). It does not depend on the model: the
 * block dimensions are derived from the grid dimensions with the same rule as
 * {@code Grid} ({@code (int) Math.sqrt(dimension)}), which gives 3x3 blocks for 9x9,
 * 4x4 for 16x16 and 5x5 for 25x25.</p>
 *
 * <p><b>Threading:</b> every method must be called from the JavaFX thread.</p>
 */
public class GridView extends GridPane {

    private static final String THIN_BORDER = "1px";
    private static final String BLOCK_BORDER = "3px";
    private static final String SMALL_BLOCK_BORDER = "2px";

    /** Initial size of the grid, used until {@link #fitTo(double, double)} is called. */
    private static final double DEFAULT_GRID_SIZE_PX = 450.0;

    /** Largest size of a cell, in pixels. */
    public static final double MAX_CELL_SIZE_PX = 60.0;

    /** Smallest size of a cell, in pixels: below it the grid overflows and must be scrolled. */
    public static final double MIN_CELL_SIZE_PX = 22.0;

    /** Below this cell size, in pixels, the block borders are thinned. */
    private static final double THIN_BLOCKS_BELOW_PX = 30.0;

    private final CellView[][] cells;

    /** Width of a block, in cells. */
    private final int blockWidth;

    /** Height of a block, in cells. */
    private final int blockHeight;

    /** Size currently applied to every cell, in pixels. */
    private double cellSize = -1;

    /**
     * Builds a new Sudoku grid with the given dimensions.
     * The number of notes per cell is the maximum
     * of the width and the height.
     *
     * @param w   width of the grid (number of columns)
     * @param h   height of the grid (number of rows)
     * @param css style sheet of the cells
     * @throws IllegalArgumentException if the width or the height is not positive
     */
    public GridView(int w, int h, String css) {
        this(w, h, css, (row, column) -> { });
    }

    /**
     * Builds a grid whose clicks are passed on to the given handler.
     *
     * @param w              width in cells
     * @param h              height in cells
     * @param css            style sheet of the cells
     * @param onCellSelected handler receiving the selected row, then the selected column
     * @throws IllegalArgumentException if a dimension is not positive
     * @throws NullPointerException     if the handler or the style sheet is null
     */
    public GridView(int w, int h, String css, BiConsumer<Integer, Integer> onCellSelected) {
        if (w <= 0 || h <= 0) {
            throw new IllegalArgumentException("Les dimensions de la grille doivent être positives.");
        }
        Objects.requireNonNull(onCellSelected, "Le gestionnaire de sélection ne peut pas être nul.");
        Objects.requireNonNull(css, "La feuille de style ne peut pas être nulle.");

        this.blockWidth = (int) Math.sqrt(w);
        this.blockHeight = (int) Math.sqrt(h);
        this.cells = new CellView[h][w];

        setAlignment(Pos.CENTER);
        setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        getStylesheets().add(css);
        buildCells(w, h, css, onCellSelected);
        applyCellSize(cellSizeFor(DEFAULT_GRID_SIZE_PX, DEFAULT_GRID_SIZE_PX));
    }

    /**
     * Resizes the cells so that the grid fills the given area as much as possible.
     * The cells stay square and between {@link #MIN_CELL_SIZE_PX} and
     * {@link #MAX_CELL_SIZE_PX}: on a very large grid, the grid then exceeds the area.
     *
     * @param availableWidth  width of the area, in pixels
     * @param availableHeight height of the area, in pixels
     */
    public void fitTo(double availableWidth, double availableHeight) {
        if (availableWidth <= 0 || availableHeight <= 0) {
            return;
        }
        applyCellSize(cellSizeFor(availableWidth, availableHeight));
    }

    /**
     * Returns the size currently applied to every cell.
     *
     * @return width and height of a cell, in pixels
     */
    public double getCellSize() {
        return cellSize;
    }

    /**
     * Computes the size of a cell for the given area, rounded down to a whole pixel.
     *
     * @param availableWidth  width of the area, in pixels
     * @param availableHeight height of the area, in pixels
     * @return the cell size, between the minimum and the maximum
     */
    private double cellSizeFor(double availableWidth, double availableHeight) {
        int columns = cells[0].length;
        int rows = cells.length;
        double fitting = Math.floor(Math.min(availableWidth / columns, availableHeight / rows));
        return Math.max(MIN_CELL_SIZE_PX, Math.min(MAX_CELL_SIZE_PX, fitting));
    }

    /**
     * Applies a size to every cell, with borders adapted to that size.
     *
     * @param size width and height of a cell, in pixels
     */
    private void applyCellSize(double size) {
        if (size == cellSize) {
            return;
        }
        cellSize = size;
        String blockBorder = size < THIN_BLOCKS_BELOW_PX ? SMALL_BLOCK_BORDER : BLOCK_BORDER;
        for (int row = 0; row < cells.length; row++) {
            for (int column = 0; column < cells[row].length; column++) {
                CellView cell = cells[row][column];
                cell.setCellSize(size);
                cell.setStyle(borderStyle(row, column, blockBorder));
            }
        }
    }

    /**
     * Returns the cell view at the given coordinates, starting at zero.
     *
     * @param row    row of the cell
     * @param column column of the cell
     * @return the cell view
     * @throws IllegalArgumentException if the coordinates are outside the grid
     */
    public CellView getCellAt(int row, int column) {
        if (row < 0 || row >= cells.length || column < 0 || column >= cells[row].length) {
            throw new IllegalArgumentException("Les coordonnées ne correspondent pas à une cellule.");
        }
        return cells[row][column];
    }

    /**
     * Creates every cell and its click handler; sizes and borders are set by
     * {@link #applyCellSize(double)}.
     *
     * @param w              width in cells
     * @param h              height in cells
     * @param css            style sheet of the cells
     * @param onCellSelected handler called after the selection has been updated visually
     */
    private void buildCells(int w, int h, String css, BiConsumer<Integer, Integer> onCellSelected) {
        int notesPerCell = Math.max(w, h);

        for (int row = 0; row < h; row++) {
            for (int column = 0; column < w; column++) {
                CellView cellView = new CellView(notesPerCell, css);
                cells[row][column] = cellView;

                int selectedRow = row;
                int selectedColumn = column;
                cellView.setOnMouseClicked(event -> {
                    selectCell(selectedRow, selectedColumn);
                    onCellSelected.accept(selectedRow, selectedColumn);
                });
                add(cellView, column, row);
            }
        }
    }

    /**
     * Computes the border style of a cell: thick border at the top or on the left
     * when the cell starts a block (except on the grid edge), thin otherwise.
     *
     * @param row         row of the cell
     * @param column      column of the cell
     * @param blockBorder width of the border between two blocks
     * @return the CSS {@code -fx-border-width} declaration of the cell
     */
    private String borderStyle(int row, int column, String blockBorder) {
        String top = (row % blockHeight == 0 && row != 0) ? blockBorder : THIN_BORDER;
        String left = (column % blockWidth == 0 && column != 0) ? blockBorder : THIN_BORDER;
        return "-fx-border-width: " + top + " 1px 1px " + left + ";";
    }

    /**
     * Updates the selection and the cross highlight around the given cell.
     *
     * @param row    row of the selected cell
     * @param column column of the selected cell
     * @throws IllegalArgumentException if the coordinates are outside the grid
     */
    private void selectCell(int row, int column) {
        getCellAt(row, column);
        for (int currentRow = 0; currentRow < cells.length; currentRow++) {
            for (int currentColumn = 0; currentColumn < cells[currentRow].length; currentColumn++) {
                boolean selected = currentRow == row && currentColumn == column;
                boolean related = currentRow == row
                        || currentColumn == column
                        || isSameBlock(currentRow, currentColumn, row, column);
                CellView cell = cells[currentRow][currentColumn];
                cell.setSelected(selected);
                cell.setHighlighted(!selected && related);
            }
        }
    }

    /**
     * Tells whether two cells belong to the same block.
     *
     * @param rowA    row of the first cell
     * @param columnA column of the first cell
     * @param rowB    row of the second cell
     * @param columnB column of the second cell
     * @return true if both cells are in the same block
     */
    private boolean isSameBlock(int rowA, int columnA, int rowB, int columnB) {
        return rowA / blockHeight == rowB / blockHeight
                && columnA / blockWidth == columnB / blockWidth;
    }

    /**
     * Marks the cell at the given coordinates as containing an error.
     *
     * @param row    row of the cell, starting at 0
     * @param column column of the cell, starting at 0
     * @throws IllegalArgumentException if the coordinates are outside the grid
     */
    public void highlightError(int row, int column) {
        getCellAt(row, column);
        cells[row][column].setError(true);
    }

    /**
     * Clears the error highlight state from all cells in the grid.
     */
    public void clearErrors() {
        for (int row = 0; row < cells.length; row++) {
            for (int column = 0; column < cells[row].length; column++) {
                cells[row][column].setError(false);
            }
        }
    }
}