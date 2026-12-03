package de.uni_passau.fim.se2.se.test_prioritisation.parent_selection;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.APLC;

import java.util.*;

public class TournamentSelection implements ParentSelection<TestOrder> {

    /**
     * A common default value for the size of the tournament.
     */
    private final static int DEFAULT_TOURNAMENT_SIZE = 5;

    /**
     * The number of participants of a tournament (before it is clamped to the population size).
     */
    private final int tournamentSize;

    /**
     * The fitness function used to rank the participants of a tournament (higher is better).
     */
    private final APLC fitnessFunction;

    /**
     * The source of randomness used to draw the participants.
     */
    private final Random random;

    /**
     * Creates a new tournament selection operator.
     *
     * @param tournamentSize  the size of the tournament, must be at least 1; if it is larger than the
     *                        population, the whole population takes part in the tournament
     * @param fitnessFunction the fitness function used to rank the test orders
     * @param random          the source of randomness
     * @throws NullPointerException     if any of the arguments is {@code null}
     * @throws IllegalArgumentException if {@code tournamentSize} is smaller than 1
     */
    // LLM-generated, see LLM/07_tournament.md
    public TournamentSelection(int tournamentSize, APLC fitnessFunction, Random random) {
        this.fitnessFunction = Objects.requireNonNull(fitnessFunction, "fitnessFunction must not be null");
        this.random = Objects.requireNonNull(random, "random must not be null");
        if (tournamentSize < 1) {
            throw new IllegalArgumentException("The tournament size must be at least 1: " + tournamentSize);
        }
        this.tournamentSize = tournamentSize;
    }

    /**
     * Creates a new tournament selection operator with a default tournament size.
     *
     * @param fitnessFunction the fitness function used to rank the test orders
     * @param random          the source of randomness
     * @throws NullPointerException if any of the arguments is {@code null}
     */
    public TournamentSelection(APLC fitnessFunction, Random random) {
        this(DEFAULT_TOURNAMENT_SIZE, fitnessFunction, random);
    }

    /**
     * Selects a single parent from a population to be evolved in the current generation of an evolutionary algorithm
     * using the tournament selection strategy.
     * <p>
     * {@code k = min(tournamentSize, population.size())} distinct participants are drawn without replacement
     * (partial Fisher-Yates shuffle of the indices, using {@code random.nextInt(remaining)}); a tournament size larger
     * than the population is therefore clamped to the population size. The participant with the highest fitness
     * ({@link APLC#maximise}) wins; on a tie the participant that was drawn first wins.
     * <p>
     * The population is not modified and the winner is the population's own element (no copy).
     *
     * @param population the population from which to select parents
     * @return the selected parent
     * @throws NullPointerException     if {@code population} is {@code null}
     * @throws IllegalArgumentException if {@code population} is empty
     */
    // LLM-generated, see LLM/07_tournament.md
    @Override
    public TestOrder selectParent(List<TestOrder> population) {
        Objects.requireNonNull(population, "population must not be null");
        final int size = population.size();
        if (size == 0) {
            throw new IllegalArgumentException("The population must not be empty.");
        }

        final int participants = Math.min(tournamentSize, size);
        final int[] indices = new int[size];
        for (int i = 0; i < size; i++) {
            indices[i] = i;
        }

        TestOrder winner = null;
        double winnerFitness = 0.0;
        for (int i = 0; i < participants; i++) {
            // draw one of the not yet drawn indices indices[i..size-1] and move it to position i
            final int pick = i + random.nextInt(size - i);
            final int drawn = indices[pick];
            indices[pick] = indices[i];
            indices[i] = drawn;

            final TestOrder candidate = population.get(drawn);
            final double fitness = fitnessFunction.maximise(candidate);
            if (winner == null || fitness > winnerFitness) {
                winner = candidate;
                winnerFitness = fitness;
            }
        }
        return winner;
    }
}
