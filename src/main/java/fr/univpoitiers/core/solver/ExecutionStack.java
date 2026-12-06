package fr.univpoitiers.core.solver;

import fr.univpoitiers.core.grid.Grid;
import fr.univpoitiers.utils.Pair;

import java.util.ArrayList;

/**
 * History of the grid states produced while solving, each paired with the {@link Bet}
 * decision that led to it.
 */
public class ExecutionStack {

	private ArrayList<Pair<Grid, Bet>> stack;

	/**
	 * Creates an empty execution stack.
	 */
	public ExecutionStack() {
		stack = new ArrayList<>();
	}

	/**
	 * Pushes a grid state together with the bet decision that produced it.
	 *
	 * @param grid the grid state to save
	 * @param bet  the bet representing the chosen value and remaining alternatives
	 * @return this {@code ExecutionStack} instance for method chaining
	 */
	public ExecutionStack stack(Grid grid, Bet bet) {
		stack.add(new Pair<Grid, Bet>()
				.setItem1(grid)
				.setItem2(bet)
		);
		return this;
	}

	/**
	 * Removes and returns the last saved state.
	 * @return the last grid state and the rule to retrieve it
	 */
	public Pair<Grid, Bet> pop() {
		return stack.removeLast();
	}

	/**
	 * Returns if the current stack is empty
	 * @return true if the stack contains no states
	 */
	public boolean isEmpty() { return stack.isEmpty(); }

	/**
	 * Clear the current stack.
	 */
	public void clear() { stack.clear(); }
}