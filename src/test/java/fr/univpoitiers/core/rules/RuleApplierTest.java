package fr.univpoitiers.core.rules;

import fr.univpoitiers.core.grid.Grid;
import fr.univpoitiers.core.solver.Bet;
import fr.univpoitiers.core.solver.Solver;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for deduction rules.
 *
 * Includes tests for KObvious, Pointing (Pair / Triple), Box/Line Reduction (Pair / Triple),
 * X-Wing, Y-Wing, Swordfish rules and First Naive.
 *
 * Each test starts from an empty 9x9 grid without any notes, then manually places
 * the necessary notes for the scenario.
 */
class RuleApplierTest {

    private Grid grid;

    @BeforeEach
    void setUp() {
        grid = new Grid(9, 9);
    }

    /** Converts (row, column) coordinates into a 1D index. */
    private static int pos(int row, int col) {
        return row * 9 + col;
    }

    /** Adds the given note to each specified cell provided as {row, column}. */
    private void addNote(int note, int[]... cells) {
        for (int[] rc : cells) {
            grid.setNote(pos(rc[0], rc[1]), note);
        }
    }

    /** Helper method checking if a cell contains a specific candidate note. */
    private boolean has(int row, int col, int note) {
        return grid.isCellContaining(pos(row, col), note);
    }

    private void populateGrid(Grid targetGrid, int[] values) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] != 0) {
                targetGrid.addNumber(i, values[i]);
            }
        }
    }

    @Nested
    @DisplayName("annotate: the grid state once executed in filled of notes")
    class Annotate {
        @BeforeEach
        void setup() {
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
        @DisplayName("The grid is already full")
        void annotate_gridAlreadyFull() {
            RuleApplier.annotate(grid);
            for (int i = 0; i < grid.getWidth() * grid.getWidth(); i++) {
                Assertions.assertTrue(grid.getNotes(i).isEmpty());
            }
        }
        @Test
        @DisplayName("A row is empty")
        void annotate_emptyRow() {
            for (int i = 0; i < grid.getWidth(); i++) {
                grid.removeNumber(i);
            }
            RuleApplier.annotate(grid);

            for (int i = 0; i < grid.getWidth(); i++) {
                assertEquals(1, grid.getNotes(i).size());
            }
            Assertions.assertTrue(grid.isCellContaining(0, 4));
            Assertions.assertTrue(grid.isCellContaining(1, 9));
            Assertions.assertTrue(grid.isCellContaining(2, 6));
            Assertions.assertTrue(grid.isCellContaining(3, 8));
            Assertions.assertTrue(grid.isCellContaining(4, 3));
            Assertions.assertTrue(grid.isCellContaining(5, 2));
            Assertions.assertTrue(grid.isCellContaining(6, 5));
            Assertions.assertTrue(grid.isCellContaining(7, 1));
            Assertions.assertTrue(grid.isCellContaining(8, 7));
        }

        @Test
        @DisplayName("A column is empty")
        void annotate_emptyColumn() {
            for (int i = 0; i <= grid.getWidth() * (grid.getWidth() - 1); i += grid.getWidth()) {
                grid.removeNumber(i);
            }
            RuleApplier.annotate(grid);

            for (int i = 0; i < grid.getWidth() * (grid.getWidth() - 1); i += grid.getWidth()) {
                assertEquals(1, grid.getNotes(i).size());
            }
            Assertions.assertTrue(grid.isCellContaining(0, 4));
            Assertions.assertTrue(grid.isCellContaining(9, 8));
            Assertions.assertTrue(grid.isCellContaining(18, 2));
            Assertions.assertTrue(grid.isCellContaining(27, 6));
            Assertions.assertTrue(grid.isCellContaining(36, 7));
            Assertions.assertTrue(grid.isCellContaining(45, 9));
            Assertions.assertTrue( grid.isCellContaining(54, 5));
            Assertions.assertTrue( grid.isCellContaining(63, 3));
            Assertions.assertTrue(grid.isCellContaining(72, 1));
        }

        @Test
        @DisplayName("A block is empty")
        void annotate_emptyBlock() {
            for (int i = 0; i <= grid.getWidth() * (grid.getBlockHeight() - 1); i += grid.getWidth()) {
                for (int j = i; j < i + grid.getBlockWidth(); j++) {
                    grid.removeNumber(j);

                }
            }
            RuleApplier.annotate(grid);

            for (int i = 0; i <= grid.getWidth() * (grid.getBlockHeight() - 1); i += grid.getWidth()) {
                for (int j = i; j < i + grid.getBlockWidth(); j++) {
                    assertEquals(1, grid.getNotes(j).size());
                }
            }
            Assertions.assertTrue(grid.isCellContaining(0, 4));
            Assertions.assertTrue(grid.isCellContaining(1, 9));
            Assertions.assertTrue(grid.isCellContaining(2, 6));
            Assertions.assertTrue(grid.isCellContaining(9, 8));
            Assertions.assertTrue(grid.isCellContaining(10, 1));
            Assertions.assertTrue(grid.isCellContaining(11, 3));
            Assertions.assertTrue(grid.isCellContaining(18, 2));
            Assertions.assertTrue(grid.isCellContaining(19, 7));
            Assertions.assertTrue(grid.isCellContaining(20, 5));
        }
    }

    @Nested
    @DisplayName("KObvious")
    class KObviousTest {

        /** Adds every given note to a single cell. */
        private void notes(int row, int col, int... values) {
            for (int v : values) {
                grid.setNote(pos(row, col), v);
            }
        }

        @Test
        @DisplayName("Pair on a row: removes both values from the rest of the row")
        void kObvious_pairOnRow_removesNotesInRow() {
            notes(0, 0, 2, 7);
            notes(0, 1, 2, 7);
            notes(0, 5, 2, 5);
            notes(0, 8, 7, 9);
            notes(1, 5, 2, 8); // outside the row: must be kept

            assertTrue(RuleApplier.KObvious(grid));

            assertTrue(has(0, 0, 2) && has(0, 0, 7), "the pair itself is kept");
            assertTrue(has(0, 1, 2) && has(0, 1, 7), "the pair itself is kept");
            assertFalse(has(0, 5, 2));
            assertTrue(has(0, 5, 5));
            assertFalse(has(0, 8, 7));
            assertTrue(has(0, 8, 9), "the last note (9) is handled");
            assertTrue(has(1, 5, 2), "a cell outside the row should not be modified");
        }

        @Test
        @DisplayName("Pair on a column: removes both values from the rest of the column")
        void kObvious_pairOnColumn_removesNotesInColumn() {
            notes(0, 3, 1, 9);
            notes(4, 3, 1, 9);
            notes(7, 3, 1, 4);
            notes(8, 3, 6, 9);

            assertTrue(RuleApplier.KObvious(grid));

            assertFalse(has(7, 3, 1));
            assertTrue(has(7, 3, 4));
            assertFalse(has(8, 3, 9));
            assertTrue(has(8, 3, 6));
        }

        @Test
        @DisplayName("Pair in a block (not aligned): removes both values from the rest of the block only")
        void kObvious_pairInBlock_removesNotesInBlock() {
            notes(0, 0, 3, 6);
            notes(1, 1, 3, 6);
            notes(2, 2, 3, 8);
            notes(0, 5, 3, 5); // same row as (0,0) but outside the block: must be kept

            assertTrue(RuleApplier.KObvious(grid));

            assertFalse(has(2, 2, 3));
            assertTrue(has(2, 2, 8));
            assertTrue(has(0, 5, 3), "a cell outside the block should not be modified");
        }

        @Test
        @DisplayName("Triple where no cell holds all 3 values ({1,2} {2,3} {1,3})")
        void kObvious_incompleteTriple_removesNotesInRow() {
            notes(3, 0, 1, 2);
            notes(3, 4, 2, 3);
            notes(3, 8, 1, 3);
            notes(3, 2, 1, 2, 3, 7);

            assertTrue(RuleApplier.KObvious(grid));

            assertFalse(has(3, 2, 1));
            assertFalse(has(3, 2, 2));
            assertFalse(has(3, 2, 3));
            assertTrue(has(3, 2, 7));
            assertTrue(has(3, 0, 1) && has(3, 0, 2), "the triple itself is kept");
            assertTrue(has(3, 4, 2) && has(3, 4, 3), "the triple itself is kept");
            assertTrue(has(3, 8, 1) && has(3, 8, 3), "the triple itself is kept");
        }

        @Test
        @DisplayName("K = 2 only: a triple is not applied")
        void kObvious_kEquals2_ignoresTriple() {
            notes(3, 0, 1, 2);
            notes(3, 4, 2, 3);
            notes(3, 8, 1, 3);
            notes(3, 2, 1, 2, 3, 7);
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.KObvious(grid, 2));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Returns false and leaves the grid unchanged when there is nothing to remove")
        void kObvious_whenNothingToRemove_returnsFalse() {
            notes(0, 0, 2, 7);
            notes(0, 1, 2, 7);
            notes(0, 5, 4, 5);
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.KObvious(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Ignores already filled cells, even if they still hold notes")
        void kObvious_ignoresFilledCells() {
            grid.addNumber(pos(0, 4), 5);
            notes(0, 4, 2, 7); // stale notes on a filled cell
            notes(0, 0, 2, 7);
            notes(0, 1, 2, 7);
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.KObvious(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Never places a value, even when a cell is left with a single note")
        void kObvious_neverPlacesValue() {
            notes(0, 0, 2, 7);
            notes(0, 1, 2, 7);
            notes(0, 8, 7, 9);

            assertTrue(RuleApplier.KObvious(grid));

            assertTrue(has(0, 8, 9));
            assertEquals(0, grid.getNumber(pos(0, 8)), "KObvious only removes notes");
        }

        @Test
        @DisplayName("Step by step: applies a single tuple per call")
        void kObvious_appliesOneTuplePerCall() {
            notes(0, 0, 2, 7);
            notes(0, 1, 2, 7);
            notes(0, 8, 2, 9);
            notes(5, 0, 4, 6);
            notes(5, 1, 4, 6);
            notes(5, 8, 4, 9);

            assertTrue(RuleApplier.KObvious(grid));
            assertFalse(has(0, 8, 2), "first pair applied");
            assertTrue(has(5, 8, 4), "second pair not applied yet");

            assertTrue(RuleApplier.KObvious(grid));
            assertFalse(has(5, 8, 4), "second pair applied on the next call");

            assertFalse(RuleApplier.KObvious(grid));
        }

        @Test
        @DisplayName("Throws IllegalArgumentException when K is outside [2, 3]")
        void kObvious_invalidK_throws() {
            assertThrows(IllegalArgumentException.class, () -> RuleApplier.KObvious(grid, 1));
            assertThrows(IllegalArgumentException.class, () -> RuleApplier.KObvious(grid, 0, 2));
            assertThrows(IllegalArgumentException.class, () -> RuleApplier.KObvious(grid, 3, 2));
        }

        @Test
        @DisplayName("Every Naked variant can be called on an empty grid without throwing")
        void kObvious_allVariants_doNotThrow() {
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KObviousPair(grid)));
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KObviousTriple(grid)));
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KObviousTuples(grid)));
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KObvious(grid)));
        }

        @Test
        @DisplayName("Tuples: naked quad (K = 4) on a row removes its values from the rest of the row")
        void kObviousTuples_quadOnRow_removesNotesInRow() {
            // (2,0), (2,2), (2,4) and (2,6) only hold 1, 2, 3 and 4 between them
            notes(2, 0, 1, 2);
            notes(2, 2, 2, 3);
            notes(2, 4, 3, 4);
            notes(2, 6, 1, 4);
            notes(2, 1, 4, 6);
            notes(2, 8, 1, 5);

            assertTrue(RuleApplier.KObviousTuples(grid));

            assertFalse(has(2, 1, 4));
            assertTrue(has(2, 1, 6));
            assertFalse(has(2, 8, 1));
            assertTrue(has(2, 8, 5));
            assertTrue(has(2, 0, 1) && has(2, 0, 2), "the quad itself is kept");
            assertTrue(has(2, 6, 1) && has(2, 6, 4), "the quad itself is kept");
        }

        @Test
        @DisplayName("Pair / Triple variants only apply their own K")
        void kObvious_pairAndTripleVariants() {
            // Incomplete naked triple {1,2} {2,3} {1,3} on row 3
            notes(3, 0, 1, 2);
            notes(3, 4, 2, 3);
            notes(3, 8, 1, 3);
            notes(3, 2, 1, 2, 3, 7);

            assertFalse(RuleApplier.KObviousPair(grid), "no naked pair here");
            assertTrue(RuleApplier.KObviousTriple(grid));
            assertTrue(has(3, 2, 7));
            assertFalse(has(3, 2, 1));
        }
    }

    @Nested
    @DisplayName("KHidden")
    class KHiddenTest {

        /** Adds every given note to a single cell. */
        private void notes(int row, int col, int... values) {
            for (int v : values) {
                grid.setNote(pos(row, col), v);
            }
        }

        @Test
        @DisplayName("Pair on a row: removes the other notes from the 2 cells only")
        void kHidden_pairOnRow_removesOtherNotesInPair() {
            // 2 and 7 can only go in (0,0) and (0,3)
            notes(0, 0, 2, 7, 4);
            notes(0, 3, 2, 7, 5, 9);
            notes(0, 6, 4, 5);
            notes(0, 8, 4, 9);

            assertTrue(RuleApplier.KHidden(grid));

            assertTrue(has(0, 0, 2) && has(0, 0, 7), "the pair values are kept");
            assertFalse(has(0, 0, 4));
            assertTrue(has(0, 3, 2) && has(0, 3, 7), "the pair values are kept");
            assertFalse(has(0, 3, 5));
            assertFalse(has(0, 3, 9), "the last note (9) is handled");
            assertTrue(has(0, 6, 4) && has(0, 6, 5), "cells outside the pair are not modified");
            assertTrue(has(0, 8, 4) && has(0, 8, 9), "cells outside the pair are not modified");
        }

        @Test
        @DisplayName("Pair on a column: removes the other notes from the 2 cells only")
        void kHidden_pairOnColumn_removesOtherNotesInPair() {
            // 1 and 8 can only go in (1,4) and (6,4)
            notes(1, 4, 1, 8, 3);
            notes(6, 4, 1, 8, 6);
            notes(2, 4, 3, 6);

            assertTrue(RuleApplier.KHidden(grid));

            assertFalse(has(1, 4, 3));
            assertFalse(has(6, 4, 6));
            assertTrue(has(1, 4, 1) && has(1, 4, 8));
            assertTrue(has(6, 4, 1) && has(6, 4, 8));
            assertTrue(has(2, 4, 3) && has(2, 4, 6), "a cell outside the pair is not modified");
        }

        @Test
        @DisplayName("Triple where no cell holds all 3 values (K = 3)")
        void kHidden_incompleteTriple_removesOtherNotes() {
            // 1, 2 and 3 can only go in (5,0), (5,3) and (5,7)
            notes(5, 0, 1, 2, 8);
            notes(5, 3, 2, 3, 9);
            notes(5, 7, 1, 3, 8, 9);
            notes(5, 5, 8, 9);

            assertTrue(RuleApplier.KHiddenTriple(grid));

            assertFalse(has(5, 0, 8));
            assertFalse(has(5, 3, 9));
            assertFalse(has(5, 7, 8));
            assertFalse(has(5, 7, 9));
            assertTrue(has(5, 0, 1) && has(5, 0, 2));
            assertTrue(has(5, 3, 2) && has(5, 3, 3));
            assertTrue(has(5, 7, 1) && has(5, 7, 3));
            assertTrue(has(5, 5, 8) && has(5, 5, 9), "a cell outside the triple is not modified");
        }

        @Test
        @DisplayName("Returns false and leaves the grid unchanged when the pair has no other note (K = 2)")
        void kHidden_whenNothingToRemove_returnsFalse() {
            // K = 2 only: with K = 3, {2, 7, 4} would be a real hidden triple here,
            // because the other empty cells of the row have no notes in this test grid.
            notes(0, 0, 2, 7);
            notes(0, 3, 2, 7);
            notes(0, 6, 4, 5);
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.KHiddenPair(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Ignores already filled cells, even if they still hold notes")
        void kHidden_ignoresFilledCells() {
            grid.addNumber(pos(0, 5), 9);
            notes(0, 5, 2, 7); // stale notes on a filled cell: must not count as a possible place
            notes(0, 0, 2, 7, 4);
            notes(0, 3, 2, 7, 5);
            notes(0, 6, 4, 5);

            assertTrue(RuleApplier.KHidden(grid));

            assertFalse(has(0, 0, 4));
            assertFalse(has(0, 3, 5));
            assertTrue(has(0, 5, 2) && has(0, 5, 7), "notes of a filled cell are not modified");
        }

        @Test
        @DisplayName("Never places a value")
        void kHidden_neverPlacesValue() {
            notes(0, 0, 2, 7, 4);
            notes(0, 3, 2, 7, 5);
            notes(0, 6, 4, 5);

            assertTrue(RuleApplier.KHidden(grid));

            assertEquals(0, grid.getNumber(pos(0, 0)), "KHidden only removes notes");
            assertEquals(0, grid.getNumber(pos(0, 3)), "KHidden only removes notes");
        }

        @Test
        @DisplayName("Step by step: applies a single tuple per call")
        void kHidden_appliesOneTuplePerCall() {
            notes(0, 0, 2, 7, 4);
            notes(0, 3, 2, 7, 5);
            notes(0, 6, 4, 5);
            notes(5, 0, 1, 6, 3);
            notes(5, 3, 1, 6, 8);
            notes(5, 6, 3, 8);

            assertTrue(RuleApplier.KHidden(grid));
            assertFalse(has(0, 0, 4), "first pair applied");
            assertTrue(has(5, 0, 3), "second pair not applied yet");

            assertTrue(RuleApplier.KHidden(grid));
            assertFalse(has(5, 0, 3), "second pair applied on the next call");
        }

        @Test
        @DisplayName("Throws IllegalArgumentException when kMin < 2 or kMin > kMax")
        void kHidden_invalidK_throws() {
            assertThrows(IllegalArgumentException.class, () -> RuleApplier.KHidden(grid, 0, 2));
            assertThrows(IllegalArgumentException.class, () -> RuleApplier.KHidden(grid, 1, 1));
            assertThrows(IllegalArgumentException.class, () -> RuleApplier.KHidden(grid, 3, 2));
        }

        @Test
        @DisplayName("Every Hidden variant can be called on an empty grid without throwing")
        void kHidden_allVariants_doNotThrow() {
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KHiddenSingle(grid)));
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KHiddenPair(grid)));
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KHiddenTriple(grid)));
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KHiddenTuples(grid)));
            assertFalse(assertDoesNotThrow(() -> RuleApplier.KHidden(grid)));
        }

        @Test
        @DisplayName("Tuples: hidden quad (K = 4) on a row removes the other notes from the 4 cells")
        void kHiddenTuples_quadOnRow_removesOtherNotes() {
            // 1, 2, 3 and 4 can only go in (2,0), (2,2), (2,4) and (2,6)
            notes(2, 0, 1, 2, 7);
            notes(2, 2, 2, 3, 8);
            notes(2, 4, 3, 4, 9);
            notes(2, 6, 1, 4, 7, 8);
            notes(2, 8, 7, 8, 9);

            assertTrue(RuleApplier.KHiddenTuples(grid));

            assertFalse(has(2, 0, 7));
            assertFalse(has(2, 2, 8));
            assertFalse(has(2, 4, 9));
            assertFalse(has(2, 6, 7));
            assertFalse(has(2, 6, 8));
            assertTrue(has(2, 0, 1) && has(2, 0, 2));
            assertTrue(has(2, 2, 2) && has(2, 2, 3));
            assertTrue(has(2, 4, 3) && has(2, 4, 4));
            assertTrue(has(2, 6, 1) && has(2, 6, 4));
            assertTrue(has(2, 8, 7) && has(2, 8, 8) && has(2, 8, 9), "a cell outside the quad is not modified");
        }

        @Test
        @DisplayName("Single: a value with only one possible cell in a row is placed")
        void kHiddenSingle_placesValue() {
            // 5 can only go in (0,4), even though the cell has 3 notes
            notes(0, 1, 6, 7);
            notes(0, 4, 5, 6, 7);
            notes(0, 7, 6, 7);

            assertTrue(RuleApplier.KHiddenSingle(grid));

            assertEquals(5, grid.getNumber(pos(0, 4)));
            assertTrue(grid.getNotes(pos(0, 4)).isEmpty(), "the filled cell has no more notes");
            assertTrue(has(0, 1, 6) && has(0, 1, 7), "other cells keep their notes");
        }

        @Test
        @DisplayName("Single: returns false and leaves the grid unchanged when every value has 2 places")
        void kHiddenSingle_whenNoSingle_returnsFalse() {
            // Each value appears twice in every row, column and block
            notes(0, 0, 1, 2);
            notes(0, 1, 1, 2);
            notes(1, 0, 1, 2);
            notes(1, 1, 1, 2);
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.KHiddenSingle(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Single: places one value per call")
        void kHiddenSingle_placesOneValuePerCall() {
            notes(0, 1, 6, 7);
            notes(0, 4, 5, 6, 7);
            notes(0, 7, 6, 7);
            notes(8, 1, 2, 3);
            notes(8, 4, 1, 2, 3);
            notes(8, 7, 2, 3);

            assertTrue(RuleApplier.KHiddenSingle(grid));
            assertEquals(5, grid.getNumber(pos(0, 4)), "first single placed");
            assertEquals(0, grid.getNumber(pos(8, 4)), "second single not placed yet");

            assertTrue(RuleApplier.KHiddenSingle(grid));
            assertEquals(1, grid.getNumber(pos(8, 4)), "second single placed on the next call");
        }
    }

    @Nested
    @DisplayName("Pointing Pair / Triple")
    class PointingTests {

        @Test
        @DisplayName("Pair on a row: removes note from the rest of the row outside the block")
        void pointingPair_onRow_removesNoteOutsideBlock() {
            int note = 4;
            // Block 0: note is present only in (0,0) and (0,1), aligned on row 0
            addNote(note, new int[]{0, 0}, new int[]{0, 1});
            // Other occurrences: on row 0 (to be removed) and on row 1 (to be kept)
            addNote(note, new int[]{0, 5}, new int[]{0, 8}, new int[]{1, 5});

            assertTrue(RuleApplier.PointingPair(grid));

            assertTrue(has(0, 0, note));
            assertTrue(has(0, 1, note));
            assertFalse(has(0, 5, note));
            assertFalse(has(0, 8, note));
            assertTrue(has(1, 5, note), "a cell outside the row should not be modified");
        }

        @Test
        @DisplayName("Pair on a column: removes note from the rest of the column outside the block")
        void pointingPair_onColumn_removesNoteOutsideBlock() {
            int note = 2;
            // Block 0: note is present only in (0,0) and (2,0), aligned on column 0
            addNote(note, new int[]{0, 0}, new int[]{2, 0});
            addNote(note, new int[]{5, 0}, new int[]{8, 0}, new int[]{5, 1});

            assertTrue(RuleApplier.PointingPair(grid));

            assertTrue(has(0, 0, note));
            assertTrue(has(2, 0, note));
            assertFalse(has(5, 0, note));
            assertFalse(has(8, 0, note));
            assertTrue(has(5, 1, note), "a cell outside the column should not be modified");
        }

        @Test
        @DisplayName("Pair: returns false if the 2 cells in the block are not aligned")
        void pointingPair_whenNotAligned_returnsFalse() {
            int note = 4;
            addNote(note, new int[]{0, 0}, new int[]{1, 1}, new int[]{0, 5});
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.PointingPair(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Pair: returns false when there is nothing to remove outside the block")
        void pointingPair_whenNothingToRemove_returnsFalse() {
            addNote(4, new int[]{0, 0}, new int[]{0, 1});
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.PointingPair(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Pair: ignores already filled cells")
        void pointingPair_ignoresFilledCells() {
            int note = 4;
            // Cell (0,5) is filled: its note should not be modified.
            // The value is placed first because addNumber clears the notes of the cell.
            grid.addNumber(pos(0, 5), 7);
            addNote(note, new int[]{0, 0}, new int[]{0, 1}, new int[]{0, 5});

            assertFalse(RuleApplier.PointingPair(grid));
            assertTrue(has(0, 5, note));
        }

        @Test
        @DisplayName("Triple: only PointingTriple applies to 3 aligned cells")
        void pointingTriple_onRow_removesNoteOutsideBlock() {
            int note = 6;
            addNote(note, new int[]{0, 0}, new int[]{0, 1}, new int[]{0, 2});
            addNote(note, new int[]{0, 5});

            assertFalse(RuleApplier.PointingPair(grid), "Pair should not process 3 cells");
            assertTrue(RuleApplier.PointingTriple(grid));

            assertTrue(has(0, 0, note));
            assertTrue(has(0, 1, note));
            assertTrue(has(0, 2, note));
            assertFalse(has(0, 5, note));
        }
    }

    @Nested
    @DisplayName("Box/Line Reduction Pair / Triple")
    class BoxLineReductionTests {

        @Test
        @DisplayName("Pair on a row: removes note from the rest of the block")
        void boxLinePair_onRow_removesNoteInRestOfBlock() {
            int note = 2;
            // Row 4: note is present only in (4,3) and (4,4), both in the central block
            addNote(note, new int[]{4, 3}, new int[]{4, 4});
            // Other cells in the central block (to be removed)
            addNote(note, new int[]{3, 3}, new int[]{5, 5});

            assertTrue(RuleApplier.boxLineReductionPair(grid));

            assertTrue(has(4, 3, note));
            assertTrue(has(4, 4, note));
            assertFalse(has(3, 3, note));
            assertFalse(has(5, 5, note));
        }

        @Test
        @DisplayName("Pair on a column: removes note from the rest of the block")
        void boxLinePair_onColumn_removesNoteInRestOfBlock() {
            int note = 6;
            // Column 4: note is present only in (3,4) and (5,4), both in the central block
            addNote(note, new int[]{3, 4}, new int[]{5, 4});
            // Other cells in central block (to be removed) + one cell outside block (to be kept)
            addNote(note, new int[]{4, 3}, new int[]{4, 5}, new int[]{4, 0});

            assertTrue(RuleApplier.boxLineReductionPair(grid));

            assertTrue(has(3, 4, note));
            assertTrue(has(5, 4, note));
            assertFalse(has(4, 3, note));
            assertFalse(has(4, 5, note));
            assertTrue(has(4, 0, note), "a cell outside the block should not be modified");
        }

        @Test
        @DisplayName("Pair: returns false if the 2 cells on the row are in different blocks")
        void boxLinePair_whenDifferentBlocks_returnsFalse() {
            addNote(1, new int[]{0, 0}, new int[]{0, 5}, new int[]{1, 1});
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.boxLineReductionPair(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Pair: returns false when there is nothing to remove in the block")
        void boxLinePair_whenNothingToRemove_returnsFalse() {
            addNote(2, new int[]{4, 3}, new int[]{4, 4});
            Grid before = new Grid(grid);

            assertFalse(RuleApplier.boxLineReductionPair(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Triple: only boxLineReductionTriple applies to 3 cells on a row")
        void boxLineTriple_onRow_removesNoteInRestOfBlock() {
            int note = 8;
            // Row 4: note is present only in (4,3), (4,4), (4,5), all in the central block
            addNote(note, new int[]{4, 3}, new int[]{4, 4}, new int[]{4, 5});
            // (3,3) in the block (to be removed), (0,3) outside the block (to be kept)
            addNote(note, new int[]{3, 3}, new int[]{0, 3});

            assertFalse(RuleApplier.boxLineReductionPair(grid), "Pair should not process 3 cells");
            assertTrue(RuleApplier.boxLineReductionTriple(grid));

            assertTrue(has(4, 3, note));
            assertTrue(has(4, 4, note));
            assertTrue(has(4, 5, note));
            assertFalse(has(3, 3, note));
            assertTrue(has(0, 3, note), "a cell outside the block should not be modified");
        }
    }

    @Nested
    @DisplayName("X-Wing")
    class XWingTests {

        @Test
        @DisplayName("X-Wing on rows: removes candidate from the rest of the two columns")
        void xWing_onRows_removesNoteInColumns() {
            int note = 3;
            // Rows 1 and 4: candidate is only present in columns 2 and 5
            addNote(note, new int[]{1, 2}, new int[]{1, 5});
            addNote(note, new int[]{4, 2}, new int[]{4, 5});

            // Other occurrences in these columns (to be removed) and one outside columns (to be kept)
            addNote(note, new int[]{7, 2}, new int[]{8, 5}, new int[]{7, 0});

            assertTrue(RuleApplier.XWing(grid));
            assertTrue(has(1, 2, note));
            assertTrue(has(1, 5, note));
            assertTrue(has(4, 2, note));
            assertTrue(has(4, 5, note));
            assertFalse(has(7, 2, note));
            assertFalse(has(8, 5, note));
            assertTrue(has(7, 0, note), "a cell outside the target columns should not be modified");
        }

        @Test
        @DisplayName("X-Wing on columns: removes candidate from the rest of the two rows")
        void xWing_onColumns_removesNoteInRows() {
            int note = 6;
            // Columns 1 and 6: candidate is only present in rows 2 and 7
            addNote(note, new int[]{2, 1}, new int[]{7, 1});
            addNote(note, new int[]{2, 6}, new int[]{7, 6});

            // Other occurrences in these rows (to be removed) and one outside rows (to be kept)
            addNote(note, new int[]{2, 3}, new int[]{7, 8}, new int[]{0, 3});

            assertTrue(RuleApplier.XWing(grid));
            assertTrue(has(2, 1, note));
            assertTrue(has(7, 1, note));
            assertTrue(has(2, 6, note));
            assertTrue(has(7, 6, note));
            assertFalse(has(2, 3, note));
            assertFalse(has(7, 8, note));
            assertTrue(has(0, 3, note), "a cell outside the target rows should not be modified");
        }

        @Test
        @DisplayName("X-Wing: returns false when there is nothing to remove")
        void xWing_whenNothingToRemove_returnsFalse() {
            int note = 2;
            addNote(note, new int[]{1, 2}, new int[]{1, 5});
            addNote(note, new int[]{4, 2}, new int[]{4, 5});

            Grid before = new Grid(grid);
            assertFalse(RuleApplier.XWing(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("X-Wing: ignores already filled cells")
        void xWing_ignoresFilledCells() {
            int note = 3;
            // Cell (7,2) is filled: its candidate should not be modified.
            // The value is placed first because addNumber clears the notes of the cell.
            grid.addNumber(pos(7, 2), 4);

            addNote(note, new int[]{1, 2}, new int[]{1, 5});
            addNote(note, new int[]{4, 2}, new int[]{4, 5});
            addNote(note, new int[]{7, 2});

            assertFalse(RuleApplier.XWing(grid));
            assertTrue(has(7, 2, note));
        }
    }

    @Nested
    @DisplayName("Y-Wing")
    class YWingTests {

        @Test
        @DisplayName("Classic Y-Wing: removes target candidate seeing both pincers")
        void yWing_removesTargetCandidate() {
            int candA = 1;
            int candB = 2;
            int candC = 3;

            // Pivot at (0,0) with {A, B}
            addNote(candA, new int[]{0, 0});
            addNote(candB, new int[]{0, 0});

            // Pincer 1 at (0,5) with {A, C} (sees pivot via row 0)
            addNote(candA, new int[]{0, 5});
            addNote(candC, new int[]{0, 5});

            // Pincer 2 at (5,0) with {B, C} (sees pivot via column 0)
            addNote(candB, new int[]{5, 0});
            addNote(candC, new int[]{5, 0});

            // Cell (5,5): sees Pincer 1 (col 5) and Pincer 2 (row 5) -> C should be removed
            addNote(candC, new int[]{5, 5});
            addNote(candA, new int[]{5, 5});

            // Control cell (7,5) seeing only Pincer 1
            addNote(candC, new int[]{7, 5});

            assertTrue(RuleApplier.YWing(grid));
            assertTrue(has(0, 0, candA));
            assertTrue(has(0, 5, candC));
            assertTrue(has(5, 0, candC));
            assertFalse(has(5, 5, candC));
            assertTrue(has(5, 5, candA));
            assertTrue(has(7, 5, candC), "a cell seeing only one pincer should not be modified");
        }

        @Test
        @DisplayName("Y-Wing: returns false if pivot has more than 2 candidates")
        void yWing_whenPivotNotBivalue_returnsFalse() {
            int candA = 1;
            int candB = 2;
            int candC = 3;

            // Pivot with 3 candidates
            addNote(candA, new int[]{0, 0});
            addNote(candB, new int[]{0, 0});
            addNote(candC, new int[]{0, 0});

            addNote(candA, new int[]{0, 5});
            addNote(candC, new int[]{0, 5});
            addNote(candB, new int[]{5, 0});
            addNote(candC, new int[]{5, 0});
            addNote(candC, new int[]{5, 5});

            Grid before = new Grid(grid);
            assertFalse(RuleApplier.YWing(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Y-Wing: returns false if pincers do not see the pivot")
        void yWing_whenWingsDoNotSeePivot_returnsFalse() {
            int candA = 1;
            int candB = 2;
            int candC = 3;

            addNote(candA, new int[]{0, 0});
            addNote(candB, new int[]{0, 0});

            // Pincer 1 sees the pivot
            addNote(candA, new int[]{0, 5});
            addNote(candC, new int[]{0, 5});

            // Pincer 2 at (7,8) shares no row, column, or block with (0,0)
            addNote(candB, new int[]{7, 8});
            addNote(candC, new int[]{7, 8});
            addNote(candC, new int[]{7, 5});

            Grid before = new Grid(grid);
            assertFalse(RuleApplier.YWing(grid));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Y-Wing: returns false when there is nothing to remove")
        void yWing_whenNothingToRemove_returnsFalse() {
            int candA = 1;
            int candB = 2;
            int candC = 3;

            addNote(candA, new int[]{0, 0});
            addNote(candB, new int[]{0, 0});
            addNote(candA, new int[]{0, 5});
            addNote(candC, new int[]{0, 5});
            addNote(candB, new int[]{5, 0});
            addNote(candC, new int[]{5, 0});

            Grid before = new Grid(grid);
            assertFalse(RuleApplier.YWing(grid));
            assertEquals(before, grid);
        }
    }

    @Nested
    @DisplayName("FirstNaive")
    class FirstNaiveTests {

        /** Fills the 9x9 grid from 81 digits (0 = empty). */
        private void load(String digits) {
            for (int p = 0; p < 81; p++) {
                int v = digits.charAt(p) - '0';
                if (v != 0) grid.addNumber(p, v);
            }
        }

        /** Checks every cell is filled and respects row/column/block constraints. */
        private void assertSolved() {
            for (int p = 0; p < 81; p++) {
                int v = grid.getNumber(p);
                assertNotEquals(0, v, "cell " + p + " should be filled");
                assertTrue(grid.checkValidValues(p, v), "cell " + p + " breaks a constraint");
            }
        }

        @Test
        @DisplayName("Places a single value on the most constrained cell (MRV) and updates Bet")
        void firstNaive_placesSingleMRVValueAndFillsBet() {
            // Row 0 has 1..8 in columns 0..7 -> cell (0,8) has only 1 valid choice (9)
            for (int col = 0; col < 8; col++) {
                grid.addNumber(pos(0, col), col + 1);
            }
            Bet bet = new Bet();

            assertTrue(RuleApplier.FirstNaive(grid, bet));
            assertEquals(pos(0, 8), bet.getPos());
            assertEquals(9, bet.getCurrent());
            assertTrue(bet.getNextChoices().isEmpty());
            assertEquals(9, grid.getNumber(pos(0, 8)));

            // Only one cell should have been modified
            assertEquals(0, grid.getNumber(pos(1, 0)));
        }

        @Test
        @DisplayName("Empty grid: picks cell 0, places 1, and stores 2..9 in Bet.nextChoices")
        void firstNaive_emptyGrid_setsFirstCellAndNextChoices() {
            Bet bet = new Bet();

            assertTrue(RuleApplier.FirstNaive(grid, bet));
            assertEquals(0, bet.getPos());
            assertEquals(1, bet.getCurrent());
            assertEquals(List.of(2, 3, 4, 5, 6, 7, 8, 9), bet.getNextChoices());
            assertEquals(1, grid.getNumber(0));
            assertEquals(0, grid.getNumber(1));
        }

        @Test
        @DisplayName("Solves a complete puzzle when integrated in Solver with rule 11")
        void firstNaive_solvesPuzzleViaSolver() {
            String puzzle = "530070000600195000098000060800060003400803001700020006060000280000419005000080079";
            String solution = "534678912672195348198342567859761423426853791713924856961537284287419635345286179";
            load(puzzle);

            Solver solver = new Solver();
            assertTrue(solver.solve(grid, new int[]{11}));
            assertSolved();
            for (int p = 0; p < 81; p++) {
                assertEquals(solution.charAt(p) - '0', grid.getNumber(p));
            }
        }

        @Test
        @DisplayName("Returns false immediately and leaves grid unchanged when a cell has no valid candidates")
        void firstNaive_deadEnd_returnsFalseWithoutModifyingGrid() {
            // Row 0 has 1..8 in columns 0..7, and 9 is already in column 8 -> cell (0,8) has 0 choices
            for (int col = 0; col < 8; col++) {
                grid.addNumber(pos(0, col), col + 1);
            }
            grid.addNumber(pos(5, 8), 9);
            Grid before = new Grid(grid);
            Bet bet = new Bet();

            assertFalse(RuleApplier.FirstNaive(grid, bet));
            assertEquals(before, grid);
        }

        @Test
        @DisplayName("Returns false on an already full grid")
        void firstNaive_fullGrid_returnsFalse() {
            load("534678912672195348198342567859761423426853791713924856961537284287419635345286179");
            Bet bet = new Bet();

            assertFalse(RuleApplier.FirstNaive(grid, bet));
        }

        @Test
        @DisplayName("Works on non-9x9 grids (e.g. 4x4)")
        void firstNaive_custom4x4Grid_placesValidCandidate() {
            Grid smallGrid = new Grid(4, 4);
            smallGrid.addNumber(0, 1);
            smallGrid.addNumber(1, 2);
            smallGrid.addNumber(2, 3);
            Bet bet = new Bet();

            assertTrue(RuleApplier.FirstNaive(smallGrid, bet));
            assertEquals(3, bet.getPos());
            assertEquals(4, bet.getCurrent());
            assertTrue(bet.getNextChoices().isEmpty());
            assertEquals(4, smallGrid.getNumber(3));
        }
    }

    @Nested
    @DisplayName("Swordfish")
    class SwordfishTests {

        @Test
        @DisplayName("Swordfish on rows: removes candidate from the rest of the 3 columns")
        void swordfish_onRows_removesNoteInColumns() {
            int note = 5;

            // 3 rows (0, 3, 6) restricted to 3 columns (1, 4, 7)
            addNote(note, new int[]{0, 1}, new int[]{0, 4});
            addNote(note, new int[]{3, 4}, new int[]{3, 7});
            addNote(note, new int[]{6, 1}, new int[]{6, 7});

            // Occurrences to remove in columns 1, 4, 7 outside these 3 rows
            addNote(note, new int[]{1, 1}, new int[]{8, 4}, new int[]{5, 7});

            // Control cell on column 0 (to be kept)
            addNote(note, new int[]{1, 0});

            assertTrue(RuleApplier.Swordfish(grid));
            assertTrue(has(0, 1, note));
            assertTrue(has(0, 4, note));
            assertTrue(has(3, 4, note));
            assertTrue(has(3, 7, note));
            assertTrue(has(6, 1, note));
            assertTrue(has(6, 7, note));

            assertFalse(has(1, 1, note));
            assertFalse(has(8, 4, note));
            assertFalse(has(5, 7, note));
            assertTrue(has(1, 0, note), "a cell outside the target columns should not be modified");
        }

        @Test
        @DisplayName("Swordfish on columns: removes candidate from the rest of the 3 rows")
        void swordfish_onColumns_removesNoteInRows() {
            int note = 1;

            // 3 columns (0, 4, 8) restricted to 3 rows (1, 2, 7)
            addNote(note, new int[]{1, 0}, new int[]{2, 0});
            addNote(note, new int[]{2, 4}, new int[]{7, 4});
            addNote(note, new int[]{1, 8}, new int[]{7, 8});

            // Occurrences to remove on rows 1, 2, 7 outside these 3 columns
            addNote(note, new int[]{1, 3}, new int[]{7, 5});

            // Control cell
            addNote(note, new int[]{5, 3});

            assertTrue(RuleApplier.Swordfish(grid));
            assertTrue(has(1, 0, note));
            assertTrue(has(2, 0, note));
            assertTrue(has(2, 4, note));
            assertTrue(has(7, 4, note));
            assertTrue(has(1, 8, note));
            assertTrue(has(7, 8, note));

            assertFalse(has(1, 3, note));
            assertFalse(has(7, 5, note));
            assertTrue(has(5, 3, note), "a cell outside the target rows should not be modified");
        }

        @Test
        @DisplayName("Swordfish: returns false when there is nothing to remove")
        void swordfish_whenNothingToRemove_returnsFalse() {
            int note = 4;
            addNote(note, new int[]{0, 1}, new int[]{0, 4});
            addNote(note, new int[]{3, 4}, new int[]{3, 7});
            addNote(note, new int[]{6, 1}, new int[]{6, 7});

            Grid before = new Grid(grid);
            assertFalse(RuleApplier.Swordfish(grid));
            assertEquals(before, grid);
        }
    }
}