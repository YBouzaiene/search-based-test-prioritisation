package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.Encoding;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.EncodingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.FitnessFunction;
import de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions.StoppingCondition;

import java.util.Objects;
import java.util.Random;


/**
 * Implements the Simulated Annealing algorithm for test order prioritisation based on
 * -----------------------------------------------------------------------------------------
 * Flow chart of the algorithm:
 * Bastien Chopard, Marco Tomassini, "An Introduction to Metaheuristics for Optimization",
 * (Springer), Ch. 4.3, Page 63
 * -----------------------------------------------------------------------------------------
 * Note we've applied a few modifications to add elitism.
 *
 * @param <E> the type of encoding
 */
public final class SimulatedAnnealing<E extends Encoding<E>> implements SearchAlgorithm<E> {

    /**
     * Number of steps of the random walk that estimates the initial temperature.
     */
    private static final int WARMUP_STEPS = 100;

    /**
     * Probability with which a worsening of the average size is accepted at the initial temperature.
     */
    private static final double INITIAL_ACCEPTANCE_PROBABILITY = 0.5;

    /**
     * Geometric cooling factor applied after every temperature stage.
     */
    private static final double COOLING = 0.9;

    /**
     * A temperature stage ends after this factor times the degrees of freedom accepted mutants.
     */
    private static final int ACCEPT_FACTOR = 12;

    /**
     * The search stops if the best energy did not improve during this number of consecutive temperature stages.
     */
    private static final int STAGNATION_STAGES = 3;

    /**
     * Smallest temperature used as starting temperature; keeps the temperature positive.
     */
    private static final double MIN_TAU = 1e-9;

    private final StoppingCondition stoppingCondition;
    private final EncodingGenerator<E> encodingGenerator;
    private final FitnessFunction<E> energy;
    private final int acceptancesPerStage;
    private final Random random;

    /**
     * Constructs a new simulated annealing algorithm.
     *
     * @param stoppingCondition the stopping condition to use
     * @param encodingGenerator the encoding generator to use
     * @param energy            the energy fitness function to use
     * @param degreesOfFreedom  the number of degrees of freedom of the problem, i.e. the number of variables that define a solution
     * @param random            the random number generator to use
     * @throws NullPointerException     if one of the objects is {@code null}
     * @throws IllegalArgumentException if {@code degreesOfFreedom} is negative
     */
    // LLM-generated, see LLM/09_simulated_annealing.md
    public SimulatedAnnealing(
            final StoppingCondition stoppingCondition,
            final EncodingGenerator<E> encodingGenerator,
            final FitnessFunction<E> energy,
            final int degreesOfFreedom,
            final Random random) {
        this.stoppingCondition = Objects.requireNonNull(stoppingCondition, "stoppingCondition must not be null");
        this.encodingGenerator = Objects.requireNonNull(encodingGenerator, "encodingGenerator must not be null");
        this.energy = Objects.requireNonNull(energy, "energy must not be null");
        this.random = Objects.requireNonNull(random, "random must not be null");
        if (degreesOfFreedom < 0) {
            throw new IllegalArgumentException("The degrees of freedom must not be negative: " + degreesOfFreedom);
        }
        this.acceptancesPerStage = ACCEPT_FACTOR * Math.max(1, degreesOfFreedom);
    }

    /**
     * Performs the Simulated Annealing algorithm to search for an optimal solution of the encoded problem.
     * Since Simulated Annealing is designed as a minimisation algorithm, optimal solutions are characterized by a minimal energy value.
     * <p>
     * Warm-up: a random starting solution {@code c} is generated and a random walk of 100 steps is performed from it.
     * The initial temperature is {@code -meanDE / ln(0.5)}, where {@code meanDE} is the mean absolute energy
     * difference between consecutive steps of the walk (starting with the energy of {@code c}); it is at least
     * {@code 1e-9}. The warm-up evaluations are <em>not</em> reported to the stopping condition. The search
     * continues from {@code c} itself (its energy is not evaluated again).
     * <p>
     * Main loop: in every temperature stage, mutants of the current solution are evaluated (and reported to the
     * stopping condition). A mutant that is better or equally good is accepted; a worse one is accepted with
     * probability {@code exp(-dE / tau)}. A stage ends after {@code 12 * max(1, degreesOfFreedom)} accepted mutants,
     * then the temperature is multiplied by 0.9. The search stops if the budget is exhausted or if none of the last
     * three stages improved the best energy. The best solution ever seen is returned (elitism); the method also
     * returns a valid solution if the budget is zero. All state is local, so the method can be called repeatedly.
     *
     * @return the solution with the lowest energy found
     */
    // LLM-generated, see LLM/09_simulated_annealing.md
    @Override
    public E findSolution() {
        notifySearchStarted();

        // warm-up (not reported to the stopping condition)
        E current = encodingGenerator.get();
        double currentEnergy = energy.minimise(current);
        double sumOfDifferences = 0.0;
        E walker = current;
        double previousEnergy = currentEnergy;
        for (int step = 0; step < WARMUP_STEPS; step++) {
            walker = walker.mutate();
            final double walkerEnergy = energy.minimise(walker);
            sumOfDifferences += Math.abs(walkerEnergy - previousEnergy);
            previousEnergy = walkerEnergy;
        }
        final double meanDifference = sumOfDifferences / WARMUP_STEPS;
        double tau = -meanDifference / Math.log(INITIAL_ACCEPTANCE_PROBABILITY);
        if (meanDifference == 0.0 || tau < MIN_TAU) {
            tau = MIN_TAU;
        }

        E best = current;
        double bestEnergy = currentEnergy;
        int stagnantStages = 0;
        while (!searchMustStop() && stagnantStages < STAGNATION_STAGES) {
            final double bestAtStageStart = bestEnergy;
            int accepted = 0;
            while (accepted < acceptancesPerStage && !searchMustStop()) {
                final E mutant = current.mutate();
                final double mutantEnergy = energy.minimise(mutant);
                notifyFitnessEvaluation();

                final double difference = mutantEnergy - currentEnergy;
                if (difference <= 0.0 || random.nextDouble() < Math.exp(-difference / tau)) {
                    current = mutant;
                    currentEnergy = mutantEnergy;
                    accepted++;
                }
                if (mutantEnergy < bestEnergy) {
                    best = mutant;
                    bestEnergy = mutantEnergy;
                }
            }
            tau *= COOLING;
            stagnantStages = bestEnergy < bestAtStageStart ? 0 : stagnantStages + 1;
        }
        return best;
    }

    @Override
    public StoppingCondition getStoppingCondition() {
        return stoppingCondition;
    }
}
