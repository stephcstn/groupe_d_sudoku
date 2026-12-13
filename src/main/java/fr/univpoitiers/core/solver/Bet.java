package fr.univpoitiers.core.solver;

import java.util.ArrayList;

/**
 * Represents a solver decision (or assumption) at a specific cell position,
 * storing the currently tested value and the remaining candidate choices for backtracking.
 */
public class Bet {
    private ArrayList<Integer> nextChoices = new ArrayList<>();
    private int pos;
    private int current;

    /**
     * Returns the candidate value currently tested at this position.
     *
     * @return the current value
     */
    public int getCurrent() {
        return current;
    }

    /**
     * Sets the candidate value currently tested at this position.
     *
     * @param current the value to set
     * @return this {@code Bet} instance for method chaining
     */
    public Bet setCurrent(int current) {
        this.current = current;
        return this;
    }

    /**
     * Returns the list of remaining alternative candidate values to try if the current choice fails.
     *
     * @return the list of remaining candidate choices
     */
    public ArrayList<Integer> getNextChoices() {
        return nextChoices;
    }

    /**
     * Sets the list of remaining alternative candidate values.
     *
     * @param nextChoices the list of candidate choices
     * @return this {@code Bet} instance for method chaining
     */
    public Bet setNextChoices(ArrayList<Integer> nextChoices) {
        this.nextChoices = nextChoices;
        return this;
    }

    /**
     * Returns the 1D grid index of the cell associated with this bet.
     *
     * @return the 1D cell position
     */
    public int getPos() {
        return pos;
    }

    /**
     * Sets the 1D grid index of the cell associated with this bet.
     *
     * @param pos the 1D cell position
     * @return this {@code Bet} instance for method chaining
     */
    public Bet setPos(int pos) {
        this.pos = pos;
        return this;
    }
}
