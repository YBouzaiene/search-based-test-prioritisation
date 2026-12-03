package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.Encoding;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.EncodingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.FitnessFunction;
import de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions.StoppingCondition;

import java.util.Objects;


/**
 * Implements a random search space exploration. To this end, a number of solutions are sampled in a
 * random fashion and the best encountered solution is returned.
 *
 * @param <E> the type of encoding
 */
public final class RandomSearch<E extends Encoding<E>> implements SearchAlgorithm<E> {

    private final StoppingCondition stoppingCondition;
    private final EncodingGenerator<E> encodingGenerator;
    private final FitnessFunction<E> fitnessFunction;

    /**
     * Constructs a new random search algorithm.
     *
     * @param stoppingCondition the stopping condition to use
     * @param encodingGenerator the encoding generator to use
     * @param fitnessFunction   the fitness function to use (higher values are better)
     * @throws NullPointerException if any of the arguments is {@code null}
     */
    // LLM-generated, see LLM/08_random_algorithms.md
    public RandomSearch(
            final StoppingCondition stoppingCondition,
            final EncodingGenerator<E> encodingGenerator,
            final FitnessFunction<E> fitnessFunction) {
        this.stoppingCondition = Objects.requireNonNull(stoppingCondition, "stoppingCondition must not be null");
        this.encodingGenerator = Objects.requireNonNull(encodingGenerator, "encodingGenerator must not be null");
        this.fitnessFunction = Objects.requireNonNull(fitnessFunction, "fitnessFunction must not be null");
    }

    /**
     * Implements a random search space exploration by generating random solutions until the stopping condition is met.
     * Every generated solution is evaluated once (with {@code maximise}) and reported to the stopping condition,
     * so a budget of {@code n} evaluations leads to exactly {@code n} sampled solutions. On a tie the solution that
     * was sampled first is kept. If the budget is zero, a single random solution is returned without evaluating it.
     * All state is local, so the method can be called repeatedly; every call starts with a fresh budget.
     *
     * @return the best solution found
     */
    // LLM-generated, see LLM/08_random_algorithms.md
    @Override
    public E findSolution() {
        notifySearchStarted();

        E best = null;
        double bestFitness = 0.0;
        while (!searchMustStop()) {
            final E candidate = encodingGenerator.get();
            final double fitness = fitnessFunction.maximise(candidate);
            notifyFitnessEvaluation();
            if (best == null || fitness > bestFitness) {
                best = candidate;
                bestFitness = fitness;
            }
        }

        if (best == null) {
            // the budget was exhausted from the beginning: return a valid but unevaluated solution
            return encodingGenerator.get();
        }
        return best;
    }

    @Override
    public StoppingCondition getStoppingCondition() {
        return stoppingCondition;
    }
}
