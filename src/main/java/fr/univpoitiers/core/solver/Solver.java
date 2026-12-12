package fr.univpoitiers.core.solver;

import fr.univpoitiers.core.grid.Grid;
import fr.univpoitiers.core.rules.RuleApplier;
import fr.univpoitiers.utils.Pair;
import javafx.css.Rule;

import java.util.*;

/**
 * Solves a Sudoku grid by repeatedly applying the deduction rules of {@link RuleApplier},
 * recording each successful step in an {@link ExecutionStack}.
 */
public class Solver implements RuleApplier {

    private final Random random = new Random();

	private final ExecutionStack executionStack;
	private Grid solvedGrid;

	/**
	 * Creates a solver for a grid whose solution is already known.
	 */
	public Solver() {
		executionStack = new ExecutionStack();
	}

	/**
	 * Replace the previous solution by another different solution of the grid.
	 * @param newSolvedGrid the new reference solution
	 */
	private void setSolvedGrid(Grid newSolvedGrid) {
		solvedGrid = newSolvedGrid;
	}

	/**
	 * Resolve the current grid based on rules that are given.
	 * @param grid - The current grid to resolve
	 * @param rules - All rules applied
	 * @return true if the grid was completely filled before all rules were exhausted
	 */
	public boolean solve(Grid grid, int[] rules) {
		int ruleApplierIndex = 0;
		boolean hasNextValue = rules.length > 0;
		executionStack.clear();
		try {
			grid.nextAvailableCell(); // Throws NoSuchElementException if there's
			RuleApplier.annotate(grid);
		} catch (NoSuchElementException e) {
			hasNextValue = false;
		}

		while (ruleApplierIndex < rules.length && hasNextValue) {
			Grid clonedGridToStack = new Grid(grid);
			Bet bet = new Bet();
			switch (rules[ruleApplierIndex]) {
				case 0:
					if (RuleApplier.lastFreeCell(grid, bet)) {
						executionStack.stack(clonedGridToStack, bet);
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 1:
					if (RuleApplier.lastRemainingCell(grid, bet)) {
						executionStack.stack(clonedGridToStack, bet);
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 2:
					if (RuleApplier.lastPossibleCell(grid, bet)) {
						executionStack.stack(clonedGridToStack, bet);
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 3:
					if (RuleApplier.BasicRules(grid, bet)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 4:
					if (RuleApplier.KObvious(grid)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 5:
					if (RuleApplier.KHidden(grid)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 6:
					if (RuleApplier.PointingPair(grid)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 7:
					if (RuleApplier.PointingTriple(grid)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 8:
					if (RuleApplier.Swordfish(grid)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 9:
					if (RuleApplier.XWing(grid)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 10:
					if (RuleApplier.YWing(grid)) {
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
				case 11:
					if (RuleApplier.FirstNaive(grid, bet)) {
						executionStack.stack(clonedGridToStack, bet);
						ruleApplierIndex = 0;
					} else {
						ruleApplierIndex++;
					}
					break;
			}
			if (ruleApplierIndex == rules.length) {
				Pair<Grid, Bet> backState;
				try {
					 backState = executionStack.pop();
				} catch (NoSuchElementException e) {
					return false;
				}
				// Unstack until we had to choose between 2 values
				while (!executionStack.isEmpty() && backState.getItem2().getNextChoices().isEmpty()) {
					backState = executionStack.pop();
					if (executionStack.isEmpty() && backState.getItem2().getNextChoices().isEmpty()) return false;
				}
				if (backState.getItem2().getNextChoices().isEmpty()) return false;
				bet = backState.getItem2();
				// Remove the next choice to put it at the same position
				bet.setCurrent(backState.getItem2().getNextChoices().removeFirst());
				clonedGridToStack = new Grid(backState.getItem1());
				// Stack again with new bet state
				executionStack.stack(clonedGridToStack, bet);
				// Then update the current grid & back in solving
				backState.getItem1().addNumber(bet.getPos(), bet.getCurrent());
                grid.copyFrom(backState.getItem1());
				ruleApplierIndex = 0;
			}
			try {
				grid.nextAvailableCell(); // Throws NoSuchElementException if there's no more cells available
			} catch (NoSuchElementException e) {
				hasNextValue = false;
			}
		}
		return ruleApplierIndex < rules.length && !hasNextValue;
	}

	/**
	 * Checks the values entered in the grid against the solution. Not implemented yet.
	 *
	 * @param grid the grid to check
	 * @param rules identifiers of the deduction rules to apply
	 * @return the positions of the wrong entries; currently always {@code null}
	 */
    public List<Integer> checkEntries(Grid grid, int[] rules) {
        int totalCells = grid.getWidth() * grid.getHeight();
        List<Integer> invalidPositions = new ArrayList<>();

        for (int pos = 0; pos < totalCells; pos++) {
            int val = grid.getNumber(pos);
            if (!grid.isLocked(pos) && val != 0 && !grid.checkValidValues(pos, val)) {
                invalidPositions.add(pos);
            }
        }

        if (!invalidPositions.isEmpty()) {
            return invalidPositions;
        }

        boolean needsResolve = (solvedGrid == null);
        if (!needsResolve) {
            for (int pos = 0; pos < totalCells; pos++) {
                int val = grid.getNumber(pos);
                if (val != 0 && val != solvedGrid.getNumber(pos)) {
                    needsResolve = true; // Le joueur s'est écarté de la solution connue
                    break;
                }
            }
        }

        if (needsResolve) {
            Grid copy = new Grid(grid);
            if (solve(copy, rules)) {
                setSolvedGrid(copy);
                return new ArrayList<>(); // Grille valide
            }

            copy = new Grid(grid); // Copie propre pour le backtracking
            if (backtrack_grid(copy,0)) {
                setSolvedGrid(copy);
                return new ArrayList<>(); // Grille valide (autre solution trouvée)
            }

            // Aucune solution n'existe : on renvoie les cases posées par le joueur qui posent problème
            for (int pos = 0; pos < totalCells; pos++) {
                int val = grid.getNumber(pos);
                if (!grid.isLocked(pos) && val != 0 && (solvedGrid == null || val != solvedGrid.getNumber(pos))) {
                    invalidPositions.add(pos);
                }
            }
        }

        return invalidPositions;
    }

	/**
   * Recursively fills the grid from the given position using randomized backtracking.
   *
   * @param grid the grid to solve
   * @param pos  the current 1D cell index
   * @return true if a valid complete solution was found, false otherwise
   */
    public boolean backtrack_grid(Grid grid, int pos) {
        int totalCells = grid.getWidth() * grid.getHeight();

        if (pos == totalCells) {
            return true;
        }

        if (grid.getNumber(pos) != 0) {
            return backtrack_grid(grid, pos + 1);
        }

        int width = grid.getWidth();
        ArrayList<Integer> candidates = new ArrayList<>(width);
        RuleApplier.fillValues(candidates, grid.getWidth());
        Collections.shuffle(candidates);

		if (!grid.getAvailableCells().isEmpty()) {
			RuleApplier.listOfValuesBlock(grid, candidates, grid.nextAvailableCell());
			RuleApplier.listOfValuesColumn(grid, candidates, grid.nextAvailableCell());
			RuleApplier.listOfValuesRow(grid, candidates, grid.nextAvailableCell());

			for (int val : candidates) {
				if (grid.checkValidValues(pos, val)) {
					grid.addNumber(pos, val);
					if (backtrack_grid(grid, pos + 1)) {
						return true;
					}

					grid.removeNumber(pos);
				}
			}
		}
		return false;
    }

	/**
	 * Generates a new valid puzzle in the given grid with the requested number of initial clues,
	 * then locks the filled cells.
	 *
	 * @param grid the grid to populate
	 * @param countNumberLasting the number of clues to keep in the generated grid
	 */
	public void generate(Grid grid,int countNumberLasting) {
        backtrack_grid(grid,0);
        setSolvedGrid(new Grid(grid));
        reduce(grid, countNumberLasting);
        grid.lockFilledCells();
	}
	
	/**
	 * Randomly removes values from a full grid until the specified number of clues remains.
	 *
	 * @param grid the grid to reduce
	 * @param countNumberLasting the number of values to keep
	 * @throws IllegalArgumentException if {@code countNumberLasting} is negative or exceeds total cells
	 */
    private void reduce(Grid grid, int countNumberLasting) {
        int totalCells = grid.getWidth() * grid.getHeight();

        if (countNumberLasting < 0 ||  countNumberLasting > totalCells) {
            throw new IllegalArgumentException("reduce error : countNumberLasting is out of bounds.");
        }

        while (totalCells - grid.getAvailableCells().size() > countNumberLasting) {
            int pos = random.nextInt(totalCells);
            if (grid.getNumber(pos) != 0) {
                grid.removeNumber(pos);
            }
        }
    }

}