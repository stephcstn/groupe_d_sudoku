package fr.univpoitiers.app;

import fr.univpoitiers.core.grid.Grid;
import fr.univpoitiers.core.solver.Solver;

import java.util.ArrayList;
import java.util.List;

/**
 * Application model: links the user interface to the core grid
 * ({@link Grid}), addressing cells by their coordinates (x = column, y = row).
 */
public class SudokuCoreModel {

    private Solver solver;
    private Grid currentGrid;
    private boolean gridLocked;

    /**
     * Generates a new grid to solve with the specified number of initial clues and locks them.
     *
     * @param cluesCount number of pre-filled clues to leave in the grid
     */
    public void generateGrid(int cluesCount) {
        Grid grid = requireGrid();
        if (solver == null) {
            solver = new Solver();
        }
        grid.resetGrid();
        solver.generate(grid, cluesCount);
        gridLocked = true;
    }

    /**
     * Creates and initializes a new grid with the given dimensions.
     *
     * @param width  width of the grid
     * @param height height of the grid
     */
    public void createGrid(int width, int height) {
        currentGrid = new Grid(width, height);
        gridLocked = false;
    }

    /**
     * Enters a value in the cell at coordinates {@code (x, y)}.
     *
     * @param value the value to enter (1 to 9), or 0 to empty the cell
     * @param x     column of the cell, starting at 0
     * @param y     row of the cell, starting at 0
     * @return true if the input was accepted
     * @throws IllegalArgumentException if the coordinates are outside the grid
     */
    public boolean input(int value, int x, int y) {
        Grid grid = requireGrid();
        int pos = grid.cellToIndex(x, y);

        if (value == 0) {
            grid.removeNumber(pos);
            return true;
        }

        List<Integer> savedNotes = grid.getNotes(pos);
        boolean accepted = grid.addNumber(pos, value);
        if (accepted) {
            for (int note : savedNotes) {
                grid.setNote(pos, note);
            }
        }
        return accepted;
    }

    /**
     * Checks the filled cells and returns the 1D indices of the invalid / conflicting cells.
     *
     * @return an array of the 1D indices of the cells containing an error
     */
    public int[] checkValidValues() {
        Grid grid = requireGrid();
        int totalCells = grid.getWidth() * grid.getHeight();
        List<Integer> invalidPositions = new ArrayList<>();

        for (int pos = 0; pos < totalCells; pos++) {
            int val = grid.getNumber(pos);
            if (val != 0 && !grid.checkValidValues(pos, val)) {
                invalidPositions.add(pos);
            }
        }
        return invalidPositions.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Checks the filled cells and returns the 1D indices of the invalid / conflicting cells.
     *
     * @param rules identifiers of the deduction rules to apply
     * @return an array of the 1D indices of the cells containing an error
     */
    public int[] checkValidValues(int[] rules) {
        Grid grid = requireGrid();
        if (solver == null) {
            solver = new Solver();
        }
        List<Integer> invalidPositions = solver.checkEntries(grid, rules);
        return invalidPositions.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Solves the current grid using the given rules.
     *
     * @param rules identifiers of the rules to apply
     * @return true if a solution was found
     */
    public boolean solve(int[] rules) {
        Grid grid = requireGrid();
        if (solver == null) {
            solver = new Solver();
        }
        return solver.solve(grid, rules);
    }

    /**
     * Completely resets the grid (every cell becomes empty again).
     */
    public void resetGrid() {
        requireGrid().resetGrid();
        gridLocked = false;
    }

    /**
     * Reads the value of the cell at coordinates {@code (x, y)}.
     *
     * @param x column of the cell, starting at 0
     * @param y row of the cell, starting at 0
     * @return the value, or 0 if the cell is empty
     * @throws IllegalArgumentException if the coordinates are outside the grid
     */
    public int getNumber(int x, int y) {
        Grid grid = requireGrid();
        return grid.getNumber(grid.cellToIndex(x, y));
    }

    /**
     * Locks every non-empty cell (to mark the initial clues of the grid).
     */
    public void lockFilledCells() {
        requireGrid().lockFilledCells();
        gridLocked = true;
    }

    /**
     * Unlocks the grid.
     */
    public void unlockGrid() {
        requireGrid().unlockGrid();
        gridLocked = false;
    }

    /**
     * Tells whether the grid is locked.
     *
     * @return true if the filled cells have been locked
     */
    public boolean isGridLocked() {
        return gridLocked;
    }

    /**
     * Clears only the digits entered by the user, keeping the locked cells.
     */
    public void clearGrid() {
        requireGrid().clearEntries();
    }

    // -------------------------------------------------------------------------
    // Méthodes pour relier la gestion des notes (candidats 1 à 9)
    // -------------------------------------------------------------------------

    /**
     * Checks whether the cell (x, y) contains a given candidate note.
     *
     * @param noteValue digit of the note, starting at 1
     * @param x         column of the cell, starting at 0
     * @param y         row of the cell, starting at 0
     * @return true if the note is active
     */
    public boolean isCellContainingNote(int noteValue, int x, int y) {
        Grid grid = requireGrid();
        return grid.isCellContaining(grid.cellToIndex(x, y), noteValue);
    }

    /**
     * Returns the current grid.
     *
     * @return the current grid
     * @throws IllegalStateException if no grid has been created
     */
    private Grid requireGrid() {
        if (currentGrid == null) {
            throw new IllegalStateException("La grille doit être créée avant d'être utilisée.");
        }
        return currentGrid;
    }

    /**
     * Tells whether the cell (x, y) is locked.
     *
     * @param x column of the cell, starting at 0
     * @param y row of the cell, starting at 0
     * @return true if the cell is locked
     */
    public boolean isCellLocked(int x, int y) {
        Grid grid = requireGrid();
        return grid.isLocked(grid.cellToIndex(x, y));
    }

    /**
     * Tells whether the cell (x, y) contains the note of a digit.
     *
     * @param noteValue digit of the note, starting at 1
     * @param x         column of the cell, starting at 0
     * @param y         row of the cell, starting at 0
     * @return true if the note is active
     */
    public boolean getNote(int noteValue, int x, int y) {
        Grid grid = requireGrid();
        return grid.isCellContaining(grid.cellToIndex(x, y), noteValue);
    }

    /**
     * Adds the note of a digit to the cell (x, y), or removes it if it is already there.
     *
     * @param noteValue digit of the note, starting at 1
     * @param x         column of the cell, starting at 0
     * @param y         row of the cell, starting at 0
     */

    public void toggleNote(int noteValue, int x, int y) {
        Grid grid = requireGrid();
        int pos = grid.cellToIndex(x, y);
        if (grid.isCellContaining(pos, noteValue)) {
            grid.removeNote(pos, noteValue);
        } else {
            grid.setNote(pos, noteValue);
        }
    }

    /**
     * Removes every note of the cell (x, y), without changing its value.
     *
     * @param x column of the cell, starting at 0
     * @param y row of the cell, starting at 0
     */
    public void clearCellNotes(int x, int y) {
        Grid grid = requireGrid();
        grid.clearNotes(grid.cellToIndex(x, y));
    }

    /**
     * Recomputes the notes of every empty cell: a digit is noted if it can still be placed
     * without conflict on the row, the column and the block. Filled cells are left untouched.
     */
    public void updateAllNotes() {
        Grid grid = requireGrid();
        int maxDigit = Math.max(grid.getWidth(), grid.getHeight());
        int totalCells = grid.getWidth() * grid.getHeight();
        for (int pos = 0; pos < totalCells; pos++) {
            if (grid.getNumber(pos) != 0) {
                continue;
            }
            grid.clearNotes(pos);
            for (int digit = 1; digit <= maxDigit; digit++) {
                if (grid.checkValidValues(pos, digit)) {
                    grid.setNote(pos, digit);
                }
            }
        }
    }

    /**
     * Converts a 1D cell index into a two-element array containing {@code [row, column]}.
     *
     * @param pos the 1D index of the cell
     * @return an array where index 0 is the row and index 1 is the column
     */
    public int[] getRowAndColumn(int pos) {
        int row = currentGrid.getRowIndex(pos);
        int column = currentGrid.getColumnIndex(pos);
        return new int[]{row, column};
    }

    /**
     * Checks whether every cell in the grid has been filled with a non-zero value.
     *
     * @return true if no empty cells remain, false otherwise
     */
    public boolean isGridComplete() {
        Grid grid = requireGrid();
        int totalCells = grid.getWidth() * grid.getHeight();
        for (int pos = 0; pos < totalCells; pos++) {
            if (grid.getNumber(pos) == 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * Enables or disables the diagonal Sudoku mode on the current grid.
     *
     * @param enabled true to activate diagonal constraints, false for standard Sudoku
     */
    public void setDiagonalMode(boolean enabled) {
        requireGrid().setDiagonal(enabled);
    }

    /**
     * Tells whether diagonal Sudoku mode is currently active.
     *
     * @return true if diagonal constraints are active
     */
    public boolean isDiagonalMode() {
        return requireGrid().isDiagonal();
    }
    
}