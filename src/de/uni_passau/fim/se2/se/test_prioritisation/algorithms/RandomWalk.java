package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.Encoding;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.EncodingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.FitnessFunction;
import de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions.StoppingCondition;

import java.util.Objects;


/**
 * Implements a random walk through the search space.
 *
 * @param <E> the type of encoding
 */
public final class RandomWalk<E extends Encoding<E>> implements SearchAlgorithm<E> {

    private final StoppingCondition stoppingCondition;
    private final EncodingGenerator<E> encodingGenerator;
    private final FitnessFunction<E> fitnessFunction;

    /**
     * Constructs a new random walk algorithm.
     *
     * @param stoppingCondition the stopping condition to use
     * @param encodingGenerator the encoding generator to use
     * @param fitnessFunction   the fitness function to use (higher values are better)
     * @throws NullPointerException if any of the arguments is {@code null}
     */
    // LLM-generated, see LLM/08_random_algorithms.md
    public RandomWalk(
            final StoppingCondition stoppingCondition,
            final EncodingGenerator<E> encodingGenerator,
            final FitnessFunction<E> fitnessFunction) {
        this.stoppingCondition = Objects.requireNonNull(stoppingCondition, "stoppingCondition must not be null");
        this.encodingGenerator = Objects.requireNonNull(encodingGenerator, "encodingGenerator must not be null");
        this.fitnessFunction = Objects.requireNonNull(fitnessFunction, "fitnessFunction must not be null");
    }

    /**
     * Implements a random walk through the search space. First, a randomly chosen configuration is used as starting point.
     * Next, the search space is explored by taking a number of consecutive steps in some direction.
     * Finally, the best encountered configuration is chosen as the solution.
     * <p>
     * Every step applies the mutation of the current configuration and always moves to the mutant, whether it is
     * better or not. Every configuration, including the starting point, is evaluated once (with {@code maximise})
     * and reported to the stopping condition, so a budget of {@code n} evaluations leads to exactly {@code n}
     * visited configurations. On a tie the configuration visited first is kept. If the budget is zero, the
     * starting point is returned without evaluating it. All state is local, so the method can be called
     * repeatedly; every call starts with a fresh budget.
     *
     * @return the best solution found
     */
    // LLM-generated, see LLM/08_random_algorithms.md
    @Override
    public E findSolution() {
        notifySearchStarted();

        E current = encodingGenerator.get();
        if (searchMustStop()) {
            // the budget was exhausted from the beginning: return the unevaluated starting point
            return current;
        }

        E best = current;
        double bestFitness = fitnessFunction.maximise(current);
        notifyFitnessEvaluation();

        while (!searchMustStop()) {
            current = current.mutate();
            final double fitness = fitnessFunction.maximise(current);
            notifyFitnessEvaluation();
            if (fitness > bestFitness) {
                best = current;
                bestFitness = fitness;
            }
        }
        return best;
    }

    @Override
    public StoppingCondition getStoppingCondition() {
        return stoppingCondition;
    }

}
