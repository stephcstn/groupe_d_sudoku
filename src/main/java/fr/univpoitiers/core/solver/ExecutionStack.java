package fr.univpoitiers.core.solver;

import fr.univpoitiers.core.grid.Grid;
import fr.univpoitiers.utils.Pair;

import java.util.ArrayList;
import java.util.EmptyStackException;

/**
 * History of the grid states produced while solving, each paired with the index of the
 * rule that led to it. Not implemented yet.
 */
public class ExecutionStack {

	private ArrayList<Pair<Grid, Integer>> stack;

	/**
	 * Creates an empty execution stack. Not implemented yet.
	 *
	 * @throws UnsupportedOperationException always, until the class is implemented
	 */
    public ExecutionStack() {
        this.stack = new ArrayList<>();
    }

	/**
	 * Pushes a grid state together with the rule that produced it. Not implemented yet.
	 *
	 * @param grid the grid state to save
	 * @param rule the index of the applied rule, or -1 for the initial annotation
	 * @throws UnsupportedOperationException always, until the method is implemented
	 */
    public void stack(Grid grid, Integer rule) {
        Pair<Grid, Integer> entry = new Pair<>();
        entry.setItem1(grid);
        entry.setItem2(rule);
        stack.add(entry);
    }

	/**
	 * Removes and returns the last saved state.
	 *
	 *
	 * empty 0x0 grid paired with rule 0, without reading the stack.</p>
	 *
	 * @return the last grid state and the rule that produced it
	 */
    public Pair<Grid, Integer> pop() {
        if (stack.isEmpty()) {
            throw new EmptyStackException();
        }
        return stack.remove(stack.size() - 1);
    }

}