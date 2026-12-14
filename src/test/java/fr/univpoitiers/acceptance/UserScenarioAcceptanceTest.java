package fr.univpoitiers.acceptance;

import fr.univpoitiers.app.SudokuCoreModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Acceptance tests for the user test scenarios of the backlog ("Users Tests" sheet):
 * T02, T05, T06, T07, T09, T10, T11, T13, T15, T18, T19 and T20.
 *
 * <p>Scenarios are played through {@link SudokuCoreModel}, the model the JavaFX controller
 * calls for every user action, so the business behaviour is checked without opening the UI.
 * What only the controller does (ignoring clicks on locked cells, highlighting errors) is
 * checked through the model state it relies on.</p>
 *
 * <p>Backlog coordinates are 1-based (row, column); the model uses 0-based (x = column, y = row).</p>
 */
class UserScenarioAcceptanceTest {

    /** Every deduction rule plus backtracking, as selected by "All rules" in the UI. */
    private static final int[] ALL_RULES = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};

    /** Classic 30-clue grid (0 = empty cell). */
    private static final int[][] VALID_GRID = {
            {5, 3, 0,  0, 7, 0,  0, 0, 0},
            {6, 0, 0,  1, 9, 5,  0, 0, 0},
            {0, 9, 8,  0, 0, 0,  0, 6, 0},

            {8, 0, 0,  0, 6, 0,  0, 0, 3},
            {4, 0, 0,  8, 0, 3,  0, 0, 1},
            {7, 0, 0,  0, 2, 0,  0, 0, 6},

            {0, 6, 0,  0, 0, 0,  2, 8, 0},
            {0, 0, 0,  4, 1, 9,  0, 0, 5},
            {0, 0, 0,  0, 8, 0,  0, 7, 9}
    };

    /**
     * 20-clue grid: a known 17-clue grid with a unique solution (17 is the minimum),
     * plus three clues of its solution at (1,1), (5,5) and (9,9).
     */
    private static final int[][] GRID_20 = {
            {6, 0, 0,  0, 0, 0,  0, 1, 0},
            {4, 0, 0,  0, 0, 0,  0, 0, 0},
            {0, 2, 0,  0, 0, 0,  0, 0, 0},

            {0, 0, 0,  0, 5, 0,  4, 0, 7},
            {0, 0, 8,  0, 4, 0,  3, 0, 0},
            {0, 0, 1,  0, 9, 0,  0, 0, 0},

            {3, 0, 0,  4, 0, 0,  2, 0, 0},
            {0, 5, 0,  1, 0, 0,  0, 0, 0},
            {0, 0, 0,  8, 0, 6,  0, 0, 9}
    };

    /** The same 17-clue grid without its clue at (1,8): 16 clues, under-constrained. */
    private static final int[][] GRID_16 = {
            {0, 0, 0,  0, 0, 0,  0, 0, 0},
            {4, 0, 0,  0, 0, 0,  0, 0, 0},
            {0, 2, 0,  0, 0, 0,  0, 0, 0},

            {0, 0, 0,  0, 5, 0,  4, 0, 7},
            {0, 0, 8,  0, 0, 0,  3, 0, 0},
            {0, 0, 1,  0, 9, 0,  0, 0, 0},

            {3, 0, 0,  4, 0, 0,  2, 0, 0},
            {0, 5, 0,  1, 0, 0,  0, 0, 0},
            {0, 0, 0,  8, 0, 6,  0, 0, 0}
    };

    /** Unique solution of {@link #GRID_20}. */
    private static final int[][] SOLUTION_20 = {
            {6, 9, 3,  7, 8, 4,  5, 1, 2},
            {4, 8, 7,  5, 1, 2,  9, 3, 6},
            {1, 2, 5,  9, 6, 3,  8, 7, 4},

            {9, 3, 2,  6, 5, 1,  4, 8, 7},
            {5, 6, 8,  2, 4, 7,  3, 9, 1},
            {7, 4, 1,  3, 9, 8,  6, 2, 5},

            {3, 1, 9,  4, 7, 5,  2, 6, 8},
            {8, 5, 6,  1, 2, 9,  7, 4, 3},
            {2, 7, 4,  8, 3, 6,  1, 5, 9}
    };

    private SudokuCoreModel model;

    @BeforeEach
    void setUp() {
        model = new SudokuCoreModel();
        model.createGrid(9, 9);
    }

    // ------------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------------

    /** Enters a value at 1-based (row, column), as the user does by selecting a cell. */
    private boolean input(int row, int col, int value) {
        return model.input(value, col - 1, row - 1);
    }

    /** Reads the value at 1-based (row, column). */
    private int valueAt(int row, int col) {
        return model.getNumber(col - 1, row - 1);
    }

    /** 1D index of the 1-based (row, column), as returned by the check. */
    private static int pos(int row, int col) {
        return (row - 1) * 9 + (col - 1);
    }

    /** Enters every clue of a grid (0 = empty cell), as the user fills it in. */
    private void load(int[][] grid) {
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                if (grid[row][col] != 0) {
                    model.input(grid[row][col], col, row);
                }
            }
        }
    }

    /** Current grid, row by row. */
    private int[][] snapshot() {
        int[][] grid = new int[9][9];
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                grid[row][col] = model.getNumber(col, row);
            }
        }
        return grid;
    }

    private int filledCount() {
        return (int) Arrays.stream(snapshot())
                .flatMapToInt(Arrays::stream)
                .filter(value -> value != 0)
                .count();
    }

    private void assertSolvedAndValid() {
        assertTrue(model.isGridComplete(), "every cell must be filled");
        assertEquals(0, model.checkValidValues().length, "no conflict on any row, column or block");
    }

    /** Every cell that was a clue keeps its value in the solved grid. */
    private void assertCluesKept(int[][] clues) {
        int[][] now = snapshot();
        for (int row = 0; row < 9; row++) {
            for (int col = 0; col < 9; col++) {
                if (clues[row][col] != 0) {
                    assertEquals(clues[row][col], now[row][col],
                            "clue at (" + (row + 1) + "," + (col + 1) + ") changed");
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // US02: add or update a cell
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("T02 (US02): a valid number entered in an empty cell is displayed, without warning")
    void t02_validNumberInEmptyCell() {
        assertTrue(input(1, 1, 4), "the input is accepted");
        assertEquals(4, valueAt(1, 1));
        assertEquals(0, model.checkValidValues().length, "no warning");
    }

    @Test
    @DisplayName("T05 (US02): a user entry can be cleared, then replaced")
    void t05_clearThenReplaceEntry() {
        input(1, 1, 4);

        assertTrue(input(1, 1, 0), "clearing (CLEAR VALUE) is accepted");
        assertEquals(0, valueAt(1, 1), "the cell is empty after clearing");

        assertTrue(input(1, 1, 7));
        assertEquals(7, valueAt(1, 1), "the new value is displayed");
    }

    @Test
    @DisplayName("T06 (US02): the initial clues are locked, the player's cells are not")
    void t06_initialCluesAreLocked() {
        load(VALID_GRID);
        model.lockFilledCells();
        input(1, 3, 4); // player entry after locking

        assertTrue(model.isGridLocked());
        assertTrue(model.isCellLocked(0, 0), "clue (1,1) is locked: the UI ignores any edit on it");
        assertFalse(model.isCellLocked(2, 0), "the player's entry (1,3) stays editable");

        model.clearGrid();
        assertEquals(5, valueAt(1, 1), "clearing the entries keeps the clue");
        assertEquals(0, valueAt(1, 3), "clearing the entries removes the player's value");
    }

    // ------------------------------------------------------------------------------------------
    // US03: automatic generation
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("T07 (US03): GENERATE gives a partially filled, valid 9x9 grid")
    void t07_generatePartialGrid() {
        model.generateGrid(30);

        assertEquals(30, filledCount(), "30 clues, as with the GENERATE button");
        assertFalse(model.isGridComplete(), "the grid is left to be played");
        assertEquals(0, model.checkValidValues().length, "the clues do not conflict");
        assertTrue(model.isGridLocked(), "the clues are locked");
        for (int i = 0; i < 81; i++) {
            boolean filled = model.getNumber(i % 9, i / 9) != 0;
            assertEquals(filled, model.isCellLocked(i % 9, i / 9), "only clues are locked (index " + i + ")");
        }
    }

    @Test
    @DisplayName("T15 (US03): a generated grid can be solved with all the rules")
    void t15_generatedGridIsSolvable() {
        model.generateGrid(30);
        int[][] clues = snapshot();

        assertTrue(model.solve(ALL_RULES));
        assertSolvedAndValid();
        assertCluesKept(clues);
    }

    // ------------------------------------------------------------------------------------------
    // US04: manual grid
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("T09 (US04): a manual grid with 20 clues is solved")
    void t09_manualGridWithTwentyClues() {
        load(GRID_20);
        assertEquals(20, filledCount());

        assertTrue(model.solve(ALL_RULES));
        assertSolvedAndValid();
        assertArrayEquals(SOLUTION_20, snapshot());
    }

    @Test
    @Disabled("KO in user testing: no warning under 17 clues is implemented yet (US04)")
    @DisplayName("T10 (US04): a manual grid with fewer than 17 clues is reported as under-constrained")
    void t10_underConstrainedGridIsReported() {
        load(GRID_16);
        assertEquals(16, filledCount());

        // Expected: a warning before solving. The model offers no way to get one yet,
        // so this test documents the missing feature and stays disabled until it exists.
        fail("No under-constrained warning is available in SudokuCoreModel");
    }

    // ------------------------------------------------------------------------------------------
    // US05: automatic resolution
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("T11 (US05): automatic resolution fills a valid grid and keeps its clues")
    void t11_automaticResolution() {
        load(VALID_GRID);

        assertTrue(model.solve(ALL_RULES));
        assertSolvedAndValid();
        assertCluesKept(VALID_GRID);
    }

    // ------------------------------------------------------------------------------------------
    // US07: diagonal constraint
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("T13 (US07): in diagonal mode, a repeated digit on the main diagonal is flagged")
    void t13_diagonalConflictIsFlagged() {
        model.setDiagonalMode(true);
        input(1, 1, 3);
        input(4, 4, 3); // different row, column and block: only the diagonal is shared

        int[] conflicts = model.checkValidValues();
        Arrays.sort(conflicts);
        assertArrayEquals(new int[]{pos(1, 1), pos(4, 4)}, conflicts,
                "both 3s of the main diagonal are flagged");
    }

    @Test
    @DisplayName("T13 (US07): without diagonal mode, the same digits are not a conflict")
    void t13_noDiagonalConflictInClassicMode() {
        input(1, 1, 3);
        input(4, 4, 3);

        assertEquals(0, model.checkValidValues().length);
    }

    // ------------------------------------------------------------------------------------------
    // US10 and US11: clear and reset
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("T18 (US10): RESET GRID empties the whole grid, clues included")
    void t18_resetEmptiesWholeGrid() {
        load(VALID_GRID);
        model.lockFilledCells();
        input(1, 3, 4);

        model.resetGrid();

        assertEquals(0, filledCount(), "every cell is empty");
        assertFalse(model.isGridLocked());
        assertFalse(model.isCellLocked(0, 0), "no cell stays locked");
    }

    @Test
    @DisplayName("T19 (US11): CLEAR ENTRIES brings the grid back to its initial state")
    void t19_clearEntriesRestoresInitialState() {
        load(VALID_GRID);
        model.lockFilledCells();
        input(1, 3, 4);
        input(2, 2, 7);

        model.clearGrid();

        assertArrayEquals(VALID_GRID, snapshot(), "only the initial clues remain");
        assertTrue(model.isCellLocked(0, 0), "the clues stay locked");
    }

    // ------------------------------------------------------------------------------------------
    // US12: annotations
    // ------------------------------------------------------------------------------------------

    @Test
    @DisplayName("T20 (US12): a note added to an empty cell is shown without filling the cell")
    void t20_noteInEmptyCell() {
        model.toggleNote(4, 0, 0);

        assertTrue(model.getNote(4, 0, 0), "note 4 is present in (1,1)");
        assertEquals(0, valueAt(1, 1), "the cell is still empty");
        assertFalse(model.isGridComplete());

        model.toggleNote(4, 0, 0);
        assertFalse(model.getNote(4, 0, 0), "toggling again removes the note");
    }
}
