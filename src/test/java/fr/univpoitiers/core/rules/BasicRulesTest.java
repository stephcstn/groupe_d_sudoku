package fr.univpoitiers.core.rules;

import fr.univpoitiers.core.grid.Grid;
import fr.univpoitiers.core.solver.Bet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assertions;

import java.util.ArrayList;

/**
 * Unit tests for the basic deduction rules in {@link RuleApplier}
 * (Last Free Cell, Last Remaining Cell, and Last Possible Cell).
 */
public class BasicRulesTest {
    private Grid grid;

    private void populateGrid(Grid targetGrid, int[] values) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] != 0) {
                targetGrid.addNumber(i, values[i]);
            }
        }
    }

    @BeforeEach
    void setUp() {
        grid = new Grid(9, 9);

        int[] initialGrid = {
                4, 9, 6, 8, 3, 2, 5, 1, 7,
                8, 1, 3, 6, 5, 7, 4, 2, 9,
                2, 7, 5, 4, 9, 1, 3, 8, 6,
                6, 4, 2, 5, 8, 9, 7, 3, 1,
                7, 3, 8, 1, 2, 6, 9, 5, 4,
                9, 5, 1, 7, 4, 3, 8, 6, 2,
                5, 6, 4, 2, 7, 8, 1, 9, 3,
                3, 2, 7, 9, 1, 5, 6, 4, 8,
                1, 8, 9, 3, 6, 4, 2, 7, 5,
        };
        populateGrid(grid, initialGrid);
    }

    @Test
    @DisplayName("fillValues : the list in parameter has been reset with 1 to k numbers.")
    void fillValues_providingList1ToKNumbers() {
        ArrayList<Integer> list = new ArrayList<>();

        list.add(100);
        RuleApplier.fillValues(list, 15);
        Assertions.assertFalse(list.contains(100));

        for (int i = 1; i <= 15; i++) {
            Assertions.assertEquals((Integer) i, list.removeFirst());
        }
    }

    /** Converts (row, column) coordinates into a 1D index. */
    private static int pos(int row, int col) {
        return row * 9 + col;
    }

    /** Empties the given cells of the solved grid, then fills the notes of the empty cells. */
    private void clearAndAnnotate(int... positions) {
        for (int p : positions) {
            grid.removeNumber(p);
        }
        RuleApplier.annotate(grid);
    }

    /** Returns an empty 9x9 grid whose cells hold every note (1 to 9). */
    private static Grid annotatedEmptyGrid() {
        Grid empty = new Grid(9, 9);
        RuleApplier.annotate(empty);
        return empty;
    }

    @Nested
    @DisplayName("lastFreeCell: a unit with a single empty cell holding a single note")
    class LastFreeCell {
        @Test
        @DisplayName("Every unit has at least 2 empty cells: nothing is placed")
        void lastFreeCell_noUnitWithOneEmptyCell() {
            clearAndAnnotate(pos(0, 0), pos(0, 1), pos(1, 0), pos(1, 1));
            Grid before = new Grid(grid);

            Assertions.assertFalse(RuleApplier.lastFreeCell(grid, new Bet()));
            Assertions.assertEquals(before, grid);
        }

        @Test
        @DisplayName("Single empty cell in its units: its only note is placed and recorded in the bet")
        void lastFreeCell_placesTheOnlyNote() {
            clearAndAnnotate(pos(0, 0));
            Bet bet = new Bet();

            Assertions.assertTrue(RuleApplier.lastFreeCell(grid, bet));
            Assertions.assertEquals(4, grid.getNumber(pos(0, 0)));
            Assertions.assertEquals(pos(0, 0), bet.getPos());
            Assertions.assertEquals(4, bet.getCurrent());
            Assertions.assertTrue(bet.getNextChoices().isEmpty());
        }

        @Test
        @DisplayName("Single empty cell without any note: nothing is placed")
        void lastFreeCell_ignoresCellWithoutNote() {
            clearAndAnnotate(pos(0, 0));
            grid.removeNote(pos(0, 0), 4);

            Assertions.assertFalse(RuleApplier.lastFreeCell(grid, new Bet()));
            Assertions.assertEquals(0, grid.getNumber(pos(0, 0)));
        }
    }

    @Nested
    @DisplayName("lastRemainingCell: a value noted in a single cell of a unit")
    class LastRemainingCell {
        @Test
        @DisplayName("Empty grid with all notes: nothing is placed")
        void lastRemainingCell_emptyGrid() {
            grid = annotatedEmptyGrid();
            Assertions.assertFalse(RuleApplier.lastRemainingCell(grid, new Bet()));
        }

        @Test
        @DisplayName("The value is only noted in one cell of the row, even if that cell has other notes")
        void lastRemainingCell_hiddenInRow() {
            grid = annotatedEmptyGrid();
            for (int col = 0; col < 9; col++) {
                if (col != 3) grid.removeNote(pos(0, col), 5);
            }
            Bet bet = new Bet();

            Assertions.assertTrue(RuleApplier.lastRemainingCell(grid, bet));
            Assertions.assertEquals(5, grid.getNumber(pos(0, 3)));
            Assertions.assertEquals(pos(0, 3), bet.getPos());
            Assertions.assertEquals(5, bet.getCurrent());
        }

        @Test
        @DisplayName("Solved grid with a 2x2 hole: the missing value of the first row is placed")
        void lastRemainingCell_solvedGridHole() {
            clearAndAnnotate(pos(0, 0), pos(0, 1), pos(1, 0), pos(1, 1));

            Assertions.assertTrue(RuleApplier.lastRemainingCell(grid, new Bet()));
            Assertions.assertEquals(4, grid.getNumber(pos(0, 0)));
        }
    }

    @Nested
    @DisplayName("lastPossibleCell: an empty cell with a single note")
    class LastPossibleCell {
        @Test
        @DisplayName("Every empty cell has several notes: nothing is placed")
        void lastPossibleCell_tooManyNotes() {
            grid = annotatedEmptyGrid();
            Assertions.assertFalse(RuleApplier.lastPossibleCell(grid, new Bet()));
        }

        @Test
        @DisplayName("A cell with a single note left gets that value")
        void lastPossibleCell_singleNote() {
            grid = annotatedEmptyGrid();
            for (int note = 1; note <= 9; note++) {
                if (note != 7) grid.removeNote(pos(4, 4), note);
            }

            Assertions.assertTrue(RuleApplier.lastPossibleCell(grid, new Bet()));
            Assertions.assertEquals(7, grid.getNumber(pos(4, 4)));
        }

        @Test
        @DisplayName("Uses the notes, not the grid: a value removed from the notes is not placed")
        void lastPossibleCell_usesNotes() {
            clearAndAnnotate(pos(2, 4));
            grid.removeNote(pos(2, 4), 9);

            Assertions.assertFalse(RuleApplier.lastPossibleCell(grid, new Bet()));
            Assertions.assertEquals(0, grid.getNumber(pos(2, 4)));
        }
    }

    @Nested
    @DisplayName("BasicRules")
    class BasicRulesWrapper {
        @Test
        @DisplayName("Applies the first basic rule that can place a value")
        void basicRules_placesAValue() {
            grid = annotatedEmptyGrid();
            for (int col = 0; col < 9; col++) {
                if (col != 3) grid.removeNote(pos(0, col), 5);
            }

            Assertions.assertTrue(RuleApplier.BasicRules(grid, new Bet()));
            Assertions.assertEquals(5, grid.getNumber(pos(0, 3)));
        }

        @Test
        @DisplayName("Returns false when no basic rule applies")
        void basicRules_nothingToDo() {
            grid = annotatedEmptyGrid();
            Assertions.assertFalse(RuleApplier.BasicRules(grid, new Bet()));
        }
    }
}
