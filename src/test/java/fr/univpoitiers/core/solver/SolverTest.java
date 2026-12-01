package fr.univpoitiers.core.solver;

import fr.univpoitiers.core.grid.Grid;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class SolverTest {
    private Grid solvedSampleGrid;
    private Solver solver;
    private final int[] allRules = {0, 1, 3, 4, 5, 6, 7, 8};

    private void populateGrid(Grid targetGrid, int[] values) {
        for (int i = 0; i < values.length; i++) {
            if (values[i] != 0) {
                targetGrid.addNumber(i, values[i]);
            }
        }
    }

    @BeforeEach
    void setUp() {
        solvedSampleGrid = new Grid(9, 9);
        solver = new Solver(null);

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
        populateGrid(solvedSampleGrid, initialGrid);
    }

    @Test
    void solve() {
        // Grille partielle simple (quelques cases retirées)
        Grid partialGrid = new Grid(solvedSampleGrid);
        partialGrid.removeNumber(0);  // était 4
        partialGrid.removeNumber(10); // était 1
        partialGrid.removeNumber(80); // était 5

        assertTrue(solver.solve(partialGrid, allRules), "La grille devrait être résolue par les règles.");
        assertTrue(partialGrid.getAvailableCells().isEmpty(), "Il ne devrait plus rester de cases vides.");
        assertEquals(4, partialGrid.getNumber(0));
        assertEquals(1, partialGrid.getNumber(10));
        assertEquals(5, partialGrid.getNumber(80));
    }

    @Test
    void checkEntries() {
        // 1. Grille valide avec solvedGrid connu -> aucune erreur
        Grid validPlayGrid = new Grid(solvedSampleGrid);
        validPlayGrid.removeNumber(0);
        validPlayGrid.removeNumber(1);
        validPlayGrid.lockFilledCells();

        Solver solverWithRef = new Solver(new Grid(solvedSampleGrid));
        validPlayGrid.addNumber(0, 4); // Bonne valeur
        assertTrue(solverWithRef.checkEntries(validPlayGrid, allRules).isEmpty());

        // 2. Erreur directe (doublon sur la ligne) -> détecte la position 0
        Grid duplicateGrid = new Grid(solvedSampleGrid);
        duplicateGrid.removeNumber(0);
        duplicateGrid.lockFilledCells();
        duplicateGrid.addNumber(0, 9); // 9 est déjà en position 1

        List<Integer> errors = solverWithRef.checkEntries(duplicateGrid, allRules);
        assertEquals(1, errors.size());
        assertTrue(errors.contains(0));

        // 3. Grille partielle avec solution alternative valide (solvedGrid == null)
        Grid emptyGrid = new Grid(9, 9);
        assertTrue(solver.checkEntries(emptyGrid, allRules).isEmpty());
    }

    @Test
    void checkEntries_deadEnd() {
        // Test d'impasse : aucun doublon immédiat, mais rend la grille insolvable
        Grid grid = new Grid(9, 9);
        // On bloque la case 0 (seule case vide en haut à gauche) en plaçant 1..8 sur sa ligne/colonne
        int[] almostFullFirstRow = {
                0, 2, 3, 4, 5, 6, 7, 8, 9,
                0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 0, 0, 0, 0, 0, 0
        };
        populateGrid(grid, almostFullFirstRow);
        grid.lockFilledCells();

        // Le joueur pose 1 en ligne 1 col 0 (position 9) : légal localement, mais empêche de mettre 1 en pos 0 !
        grid.addNumber(9, 1);

        List<Integer> errors = solver.checkEntries(grid, allRules);
        assertFalse(errors.isEmpty(), "L'impasse devrait être détectée.");
        assertTrue(errors.contains(9));
    }

    @Test
    void backtrack_grid() {
        Grid emptyGrid = new Grid(9, 9);
        assertTrue(solver.backtrack_grid(emptyGrid, 0), "Le backtracking doit remplir une grille vide.");
        assertTrue(emptyGrid.getAvailableCells().isEmpty(), "Toutes les cases doivent être remplies.");

        // Vérifie que chaque chiffre posé respecte les règles du Sudoku
        for (int pos = 0; pos < 81; pos++) {
            int val = emptyGrid.getNumber(pos);
            assertTrue(val >= 1 && val <= 9);
            assertTrue(emptyGrid.checkValidValues(pos, val), "Valeur invalide à la position " + pos);
        }
    }

    @Test
    void generate() {
        Grid generatedGrid = new Grid(9, 9);
        int cluesCount = 30;

        solver.generate(generatedGrid, cluesCount);

        int filledCount = 81 - generatedGrid.getAvailableCells().size();
        assertEquals(cluesCount, filledCount, "La grille doit contenir exactement " + cluesCount + " indices.");

        // Vérifie que toutes les cases non vides sont verrouillées et valides
        for (int pos = 0; pos < 81; pos++) {
            int val = generatedGrid.getNumber(pos);
            if (val != 0) {
                assertTrue(generatedGrid.isLocked(pos), "La case pré-remplie " + pos + " doit être verrouillée.");
                assertTrue(generatedGrid.checkValidValues(pos, val));
            } else {
                assertFalse(generatedGrid.isLocked(pos), "La case vide " + pos + " ne doit pas être verrouillée.");
            }
        }

        // Vérifie les exceptions hors bornes de reduce via generate
        assertThrows(IllegalArgumentException.class, () -> solver.generate(new Grid(9, 9), -1));
        assertThrows(IllegalArgumentException.class, () -> solver.generate(new Grid(9, 9), 82));
    }
}