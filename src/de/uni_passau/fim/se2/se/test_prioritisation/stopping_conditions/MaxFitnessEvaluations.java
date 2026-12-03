package de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions;

/**
 * Stopping condition that stops the search after a specified number of fitness evaluations.
 * <p>
 * A budget of {@code n} fitness evaluations is exhausted after exactly {@code n} reported evaluations.
 * A budget of {@code 0} is exhausted from the very beginning.
 */
public class MaxFitnessEvaluations implements StoppingCondition {

    /**
     * The allocated budget, i.e. the maximum number of fitness evaluations.
     */
    private final int maxFitnessEvaluations;

    /**
     * The number of fitness evaluations consumed so far. Never exceeds {@link #maxFitnessEvaluations}.
     */
    private int evaluations;

    /**
     * Creates a new stopping condition with the given budget of fitness evaluations.
     * A budget of {@code 0} is allowed; such a condition requests the search to stop immediately.
     *
     * @param maxFitnessEvaluations the maximum number of fitness evaluations, must not be negative
     * @throws IllegalArgumentException if {@code maxFitnessEvaluations} is negative
     */
    // LLM-generated, see LLM/04_max_fitness_evaluations.md
    public MaxFitnessEvaluations(final int maxFitnessEvaluations) {
        if (maxFitnessEvaluations < 0) {
            throw new IllegalArgumentException(
                    "The maximum number of fitness evaluations must not be negative: " + maxFitnessEvaluations);
        }
        this.maxFitnessEvaluations = maxFitnessEvaluations;
        this.evaluations = 0;
    }

    /**
     * Resets the search budget: all previously consumed fitness evaluations are discarded.
     * May be called at any time, also on a fresh or an exhausted stopping condition.
     */
    // LLM-generated, see LLM/04_max_fitness_evaluations.md
    @Override
    public void notifySearchStarted() {
        evaluations = 0;
    }

    /**
     * Consumes one fitness evaluation of the budget. The consumed amount saturates at the budget, so
     * additional notifications after the budget is exhausted have no further effect (and can never overflow).
     */
    // LLM-generated, see LLM/04_max_fitness_evaluations.md
    @Override
    public void notifyFitnessEvaluation() {
        if (evaluations < maxFitnessEvaluations) {
            evaluations++;
        }
    }

    /**
     * Tells whether the budget is exhausted, i.e. whether at least as many fitness evaluations as allowed have
     * been reported since the search started. For a budget of {@code 0} this is {@code true} from the beginning.
     *
     * @return {@code true} if the consumed evaluations have reached the budget, {@code false} otherwise
     */
    // LLM-generated, see LLM/04_max_fitness_evaluations.md
    @Override
    public boolean searchMustStop() {
        return evaluations >= maxFitnessEvaluations;
    }

    /**
     * Returns the fraction of the budget that has been consumed, a value in the interval [0, 1]:
     * {@code 0.0} before the first evaluation and {@code 1.0} once the budget is exhausted.
     * For a budget of {@code 0} the budget is considered fully consumed, so {@code 1.0} is returned
     * (no division by zero).
     *
     * @return the fraction of the search budget that has already been consumed
     */
    // LLM-generated, see LLM/04_max_fitness_evaluations.md
    @Override
    public double getProgress() {
        if (maxFitnessEvaluations == 0) {
            return 1.0;
        }
        return evaluations / (double) maxFitnessEvaluations;
    }
}
