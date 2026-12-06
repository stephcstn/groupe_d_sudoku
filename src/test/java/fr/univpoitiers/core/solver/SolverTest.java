package fr.univpoitiers.core.solver;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.*;
import org.mockito.InOrder;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import fr.univpoitiers.core.grid.Grid;
import fr.univpoitiers.core.rules.RuleApplier;

/**
 * Unit and integration tests for {@link Solver}, covering rule propagation,
 * backtracking with {@link Bet}, entry validation, and puzzle generation.
 */
@Timeout(value = 20, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
public class SolverTest {
    private Grid solvedSampleGrid;
    private Solver solver;
    private int[] allRules;

    private static final int[] PROPAGATION_ET_PARI = {2, 11};
    private static final int[] PROPAGATION_SEULE = {2};

    private static final String SOLUTION =
            "534678912672195348198342567859761423426853791713924856961537284287419635345286179";
    /** Résoluble sans aucun pari. */
    private static final String SANS_PARI =
            "034678912672105348198342560809761423426850791713924056961037284287419605345286170";
    /**
     * Solution unique (SOLUTION). La règle 2 seule est bloquée (aucune case à une seule note) :
     * il faut parier. 1re case libre : {3,5}, 3 est faux (13 valeurs forcées puis impasse), donc 1 retour arrière.
     */
    private static final String UN_RETOUR =
            "000608912672195308000302007009760423406003091013904056961030204007419035045000070";
    /** UN_RETOUR + un indice faux (4 en case 4, sans doublon) : les deux paris de la 1re case échouent. */
    private static final String INSOLUBLE_APRES_PARIS =
            "000648912672195308000302007009760423406003091013904056961030204007419035045000070";
    /** La 1re case n'a aucun candidat : la pile reste vide. */
    private static final String IMPASSE_IMMEDIATE =
            "012345678900000000000000000000000000000000000000000000000000000000000000000000000";
    /** 1re case forcée à 1, puis la 2e n'a aucun candidat : un seul état empilé, sans autre choix. */
    private static final String IMPASSE_APRES_VALEUR_FORCEE =
            "003456789020000000000000000000000000000000000000000000000000000000000000000000000";
    /** Grille difficile à solution unique : nombreux paris imbriqués. */
    private static final String DIFFICILE =
            "800000000003600000070090200050007000000045700000100030001000068008500010090000400";
    private static final String DIFFICILE_SOLUTION =
            "812753649943682175675491283154237896369845721287169534521974368438526917796318452";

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
        solver = new Solver();
        allRules = new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};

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

    // ===== ADAPTER ICI si vos constructeurs diffèrent =====
    private static Solver nouveauSolver() {
        return new Solver(); // une instance par appel : executionStack n'est pas vidée par solve
    }

    private static Grid grille(String valeurs) {
        Grid grid = new Grid(9, 9);
        for (int i = 0; i < 81; i++) {
            int v = valeurs.charAt(i) - '0';
            if (v != 0) grid.addNumber(i, v);
        }
        return grid;
    }
    // ======================================================

    private static String texte(Grid grid) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 81; i++) sb.append(grid.getNumber(i));
        return sb.toString();
    }

    @Nested
    @DisplayName("Fonctionnels : valeur de retour")
    class Retour {

        @Test
        void vraiSansPari() {
            assertTrue(nouveauSolver().solve(grille(SANS_PARI), PROPAGATION_SEULE));
        }

        @Test
        void vraiSurGrilleDejaPleine() {
            assertTrue(nouveauSolver().solve(grille(SOLUTION), PROPAGATION_SEULE));
        }

        @Test
        void fauxSansRegle() {
            assertFalse(nouveauSolver().solve(grille(UN_RETOUR), new int[0]));
        }

        @Test
        void vraiAvecUnRetourArriere() {
            assertTrue(nouveauSolver().solve(grille(UN_RETOUR), PROPAGATION_ET_PARI));
        }

        @Test
        void vraiAvecRetoursImbriques() {
            assertTrue(nouveauSolver().solve(grille(DIFFICILE), PROPAGATION_ET_PARI));
        }

        @Test
        void fauxQuandTousLesParisEchouent() {
            assertFalse(nouveauSolver().solve(grille(INSOLUBLE_APRES_PARIS), PROPAGATION_ET_PARI));
        }

        @Test
        void fauxSansExceptionSiPileVide() {
            assertFalse(nouveauSolver().solve(grille(IMPASSE_IMMEDIATE), PROPAGATION_ET_PARI));
        }

        @Test
        void fauxSansExceptionSiSeulEtatSansAlternative() {
            assertFalse(nouveauSolver().solve(grille(IMPASSE_APRES_VALEUR_FORCEE), PROPAGATION_ET_PARI));
        }

        @Test
        @DisplayName("Sans règle de pari, solve rend false sans lever d'exception")
        void fauxSansReglePari() {
            assertFalse(nouveauSolver().solve(grille(UN_RETOUR), PROPAGATION_SEULE));
        }
    }

    @Nested
    @DisplayName("Fonctionnels : contenu de la grille de l'appelant")
    class Contenu {

        @Test
        void solutionSansPari() {
            Grid grid = grille(SANS_PARI);
            nouveauSolver().solve(grid, PROPAGATION_SEULE);
            assertEquals(SOLUTION, texte(grid));
        }

        @Test
        void solutionApresUnRetourArriere() {
            Grid grid = grille(UN_RETOUR);
            nouveauSolver().solve(grid, PROPAGATION_ET_PARI);
            assertEquals(SOLUTION, texte(grid));
        }

        @Test
        void solutionApresRetoursImbriques() {
            Grid grid = grille(DIFFICILE);
            nouveauSolver().solve(grid, PROPAGATION_ET_PARI);
            assertEquals(DIFFICILE_SOLUTION, texte(grid));
        }
    }

    /** Les règles sont simulées : seule la mécanique de solve est testée. */
    @Nested
    @DisplayName("Structurels : enchaînement des règles et retour arrière")
    class Structure {

        @Test
        void grillePleineSansAnnotationNiRegle() {
            Grid grid = grille(SOLUTION);
            try (MockedStatic<RuleApplier> regles = Mockito.mockStatic(RuleApplier.class)) {
                assertTrue(nouveauSolver().solve(grid, PROPAGATION_ET_PARI));
                regles.verifyNoInteractions();
            }
        }

        @Test
        @DisplayName("Après un succès, on repart de la première règle ; annotate est appelé une fois")
        void repriseALaPremiereRegle() {
            Grid grid = grille("00" + SOLUTION.substring(2));
            try (MockedStatic<RuleApplier> regles = Mockito.mockStatic(RuleApplier.class)) {
                // règle 2 : échec puis succès sur la case 1
                regles.when(() -> RuleApplier.lastPossibleCell(any(), any()))
                        .thenReturn(false)
                        .thenAnswer(appel -> {
                            Grid g = appel.getArgument(0);
                            Bet bet = appel.getArgument(1);
                            bet.setPos(1).setCurrent(3).setNextChoices(new ArrayList<>());
                            return g.addNumber(1, 3);
                        });
                // règle 11 : remplit la case 0
                regles.when(() -> RuleApplier.FirstNaive(any(), any()))
                        .thenAnswer(appel -> {
                            Grid g = appel.getArgument(0);
                            Bet bet = appel.getArgument(1);
                            bet.setPos(0).setCurrent(5).setNextChoices(new ArrayList<>());
                            return g.addNumber(0, 5);
                        });

                assertTrue(nouveauSolver().solve(grid, PROPAGATION_ET_PARI));

                InOrder ordre = Mockito.inOrder(RuleApplier.class);
                ordre.verify(regles, () -> RuleApplier.annotate(any()));
                ordre.verify(regles, () -> RuleApplier.lastPossibleCell(any(), any()));
                ordre.verify(regles, () -> RuleApplier.FirstNaive(any(), any()));
                ordre.verify(regles, () -> RuleApplier.lastPossibleCell(any(), any()));
                regles.verify(() -> RuleApplier.annotate(any()), Mockito.times(1));
            }
        }

        @Test
        @DisplayName("Le retour arrière restaure l'état d'avant le pari et essaie le choix suivant")
        void restaurationEtChoixSuivant() {
            String depart = "000" + SOLUTION.substring(3);
            List<String> etatsVus = new ArrayList<>();
            try (MockedStatic<RuleApplier> regles = Mockito.mockStatic(RuleApplier.class)) {
                // Pari unique sur la case 0 : 9 (faux), alternative 5
                regles.when(() -> RuleApplier.FirstNaive(any(), any()))
                        .thenAnswer(appel -> {
                            Grid g = appel.getArgument(0);
                            if (g.getNumber(0) != 0) return false;
                            Bet bet = appel.getArgument(1);
                            bet.setPos(0).setCurrent(9).setNextChoices(new ArrayList<>(List.of(5)));
                            return g.addNumber(0, 9);
                        });
                // règle 2 : après 9, force un 7 puis bloque ; après 5, force 3 puis 4
                regles.when(() -> RuleApplier.lastPossibleCell(any(), any()))
                        .thenAnswer(appel -> {
                            Grid g = appel.getArgument(0);
                            int a = g.getNumber(0), b = g.getNumber(1), c = g.getNumber(2);
                            etatsVus.add("" + a + b + c);
                            int pos, valeur;
                            if (a == 9 && b == 0)                { pos = 1; valeur = 7; }
                            else if (a == 5 && b == 0)           { pos = 1; valeur = 3; }
                            else if (a == 5 && b == 3 && c == 0) { pos = 2; valeur = 4; }
                            else return false;
                            Bet bet = appel.getArgument(1);
                            bet.setPos(pos).setCurrent(valeur).setNextChoices(new ArrayList<>());
                            return g.addNumber(pos, valeur);
                        });
                assertTrue(nouveauSolver().solve(grille(depart), PROPAGATION_ET_PARI));
                // "500" : le 7 posé après le mauvais pari a bien été effacé
                assertEquals(List.of("000", "900", "970", "500", "530"), etatsVus);
            }
        }
    }

    @Test
    void checkEntries() {
        Grid validPlayGrid = new Grid(solvedSampleGrid);
        validPlayGrid.removeNumber(0);
        validPlayGrid.removeNumber(1);
        validPlayGrid.lockFilledCells();

        Solver solverWithRef = new Solver();
        validPlayGrid.addNumber(0, 4);
        assertTrue(solverWithRef.checkEntries(validPlayGrid, allRules).isEmpty());

        Grid duplicateGrid = new Grid(solvedSampleGrid);
        duplicateGrid.removeNumber(0);
        duplicateGrid.lockFilledCells();
        duplicateGrid.addNumber(0, 9);

        List<Integer> errors = solverWithRef.checkEntries(duplicateGrid, allRules);
        assertEquals(1, errors.size());
        assertTrue(errors.contains(0));

        Grid emptyGrid = new Grid(9, 9);
        assertTrue(solver.checkEntries(emptyGrid, allRules).isEmpty());
    }

    @Test
    void checkEntries_deadEnd() {
        Grid grid = new Grid(9, 9);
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

        for (int pos = 0; pos < 81; pos++) {
            int val = emptyGrid.getNumber(pos);
            assertTrue(val >= 1 && val <= 9);
            emptyGrid.removeNumber(pos);
            assertTrue(emptyGrid.checkValidValues(pos, val), "Valeur invalide à la position " + pos);
            emptyGrid.addNumber(pos, val);
        }
    }

    @Test
    void generate() {
        Grid generatedGrid = new Grid(9, 9);
        int cluesCount = 30;

        solver.generate(generatedGrid, cluesCount);

        int filledCount = 81 - generatedGrid.getAvailableCells().size();
        assertEquals(cluesCount, filledCount, "La grille doit contenir exactement " + cluesCount + " indices.");

        for (int pos = 0; pos < 81; pos++) {
            int val = generatedGrid.getNumber(pos);
            if (val != 0) {
                assertTrue(generatedGrid.isLocked(pos), "La case pré-remplie " + pos + " doit être verrouillée.");
                generatedGrid.removeNumber(pos);
                assertTrue(generatedGrid.checkValidValues(pos, val));
                generatedGrid.addNumber(pos, val);
            } else {
                assertFalse(generatedGrid.isLocked(pos), "La case vide " + pos + " ne doit pas être verrouillée.");
            }
        }

        assertThrows(IllegalArgumentException.class, () -> solver.generate(new Grid(9, 9), -1));
        assertThrows(IllegalArgumentException.class, () -> solver.generate(new Grid(9, 9), 82));
    }
}