package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.crossover.Crossover;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.Encoding;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.EncodingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.FitnessFunction;
import de.uni_passau.fim.se2.se.test_prioritisation.parent_selection.ParentSelection;
import de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions.StoppingCondition;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * A simple generational genetic algorithm with elitism.
 * <p>
 * The population consists of {@value #POPULATION_SIZE} individuals. In every generation the
 * {@value #ELITE_COUNT} best individuals are copied unchanged into the next population; the remaining slots are
 * filled with children: two parents are selected and recombined with the probability
 * {@value #CROSSOVER_PROBABILITY} (otherwise a copy of one selected parent is used) and the result is mutated.
 * The new population replaces the old one.
 *
 * @param <E> the type of encoding
 */
public final class SimpleGeneticAlgorithm<E extends Encoding<E>> implements SearchAlgorithm<E> {

    /**
     * The number of individuals of a population.
     */
    private static final int POPULATION_SIZE = 20;

    /**
     * The number of best individuals that are copied unchanged into the next generation.
     */
    private static final int ELITE_COUNT = 2;

    /**
     * The probability that two parents are recombined to create a child.
     */
    private static final double CROSSOVER_PROBABILITY = 0.8;

    private final StoppingCondition stoppingCondition;
    private final EncodingGenerator<E> encodingGenerator;
    private final FitnessFunction<E> fitnessFunction;
    private final Crossover<E> crossover;
    private final ParentSelection<E> parentSelection;
    private final Random random;

    /**
     * An individual together with its (cached) fitness.
     */
    private static final class Individual<E> {
        private final E encoding;
        private final double fitness;

        private Individual(final E encoding, final double fitness) {
            this.encoding = encoding;
            this.fitness = fitness;
        }
    }

    /**
     * Creates a new simple genetic algorithm with the given components.
     *
     * @param stoppingCondition the stopping condition to be used by the genetic algorithm
     * @param encodingGenerator the encoding generator used to create the initial population
     * @param fitnessFunction   the fitness function used to evaluate the quality of the individuals in the population
     * @param crossover         the crossover operator used to create offspring from parents
     * @param parentSelection   the parent selection operator used to select parents for the next generation
     * @param random            the source of randomness for this algorithm
     * @throws NullPointerException if one of the arguments is {@code null}
     */
    // LLM-generated, see LLM/10_genetic_algorithm.md
    public SimpleGeneticAlgorithm(
            final StoppingCondition stoppingCondition,
            final EncodingGenerator<E> encodingGenerator,
            final FitnessFunction<E> fitnessFunction,
            final Crossover<E> crossover,
            final ParentSelection<E> parentSelection,
            final Random random) {
        this.stoppingCondition = Objects.requireNonNull(stoppingCondition, "stoppingCondition must not be null");
        this.encodingGenerator = Objects.requireNonNull(encodingGenerator, "encodingGenerator must not be null");
        this.fitnessFunction = Objects.requireNonNull(fitnessFunction, "fitnessFunction must not be null");
        this.crossover = Objects.requireNonNull(crossover, "crossover must not be null");
        this.parentSelection = Objects.requireNonNull(parentSelection, "parentSelection must not be null");
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    /**
     * Runs the genetic algorithm to find a solution to the given problem.
     * <p>
     * Every individual that is created (initial population and children) is evaluated exactly once with
     * {@code maximise} and reported to the stopping condition; the elite individuals are copied with their cached
     * fitness and are not evaluated again, so a budget of {@code n} evaluations is used up completely and never
     * exceeded. If the budget ends in the middle of the initial population or of a generation, the search stops
     * immediately (a partial generation is dropped). If the budget is zero, a single random individual is returned
     * without evaluating it. All state is local, so the method can be called repeatedly.
     *
     * @return the best individual found by the genetic algorithm (the best one ever seen, on a tie the first one)
     */
    // LLM-generated, see LLM/10_genetic_algorithm.md
    @Override
    public E findSolution() {
        notifySearchStarted();

        // initial population
        List<Individual<E>> population = new ArrayList<>();
        Individual<E> best = null;
        while (population.size() < POPULATION_SIZE && !searchMustStop()) {
            final E encoding = encodingGenerator.get();
            final double fitness = fitnessFunction.maximise(encoding);
            notifyFitnessEvaluation();
            final Individual<E> individual = new Individual<>(encoding, fitness);
            population.add(individual);
            if (best == null || fitness > best.fitness) {
                best = individual;
            }
        }
        if (best == null) {
            // the budget was exhausted from the beginning: return a valid but unevaluated solution
            return encodingGenerator.get();
        }

        while (!searchMustStop()) {
            final int size = population.size();
            final List<E> parents = new ArrayList<>(size);
            for (final Individual<E> individual : population) {
                parents.add(individual.encoding);
            }

            // elitism: the best individuals are copied unchanged, together with their known fitness
            final List<Individual<E>> sorted = new ArrayList<>(population);
            sorted.sort((first, second) -> Double.compare(second.fitness, first.fitness));
            final List<Individual<E>> nextPopulation = new ArrayList<>(size);
            for (int i = 0; i < Math.min(ELITE_COUNT, size); i++) {
                final Individual<E> elite = sorted.get(i);
                nextPopulation.add(new Individual<>(elite.encoding.deepCopy(), elite.fitness));
            }

            // fill the remaining slots with mutated children
            while (nextPopulation.size() < size && !searchMustStop()) {
                final E parent1 = parentSelection.selectParent(parents);
                final E child;
                if (random.nextDouble() < CROSSOVER_PROBABILITY) {
                    final E parent2 = parentSelection.selectParent(parents);
                    child = crossover.apply(parent1, parent2).mutate();
                } else {
                    child = parent1.deepCopy().mutate();
                }
                final double fitness = fitnessFunction.maximise(child);
                notifyFitnessEvaluation();
                final Individual<E> individual = new Individual<>(child, fitness);
                nextPopulation.add(individual);
                if (fitness > best.fitness) {
                    best = individual;
                }
            }
            population = nextPopulation;
        }
        return best.encoding;
    }

    @Override
    public StoppingCondition getStoppingCondition() {
        return stoppingCondition;
    }
}
