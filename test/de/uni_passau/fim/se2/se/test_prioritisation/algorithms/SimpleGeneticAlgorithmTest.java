package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingCrossover;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingFitness;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingSelection;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingStop;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.ScriptedGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.ScriptedMutation;
import de.uni_passau.fim.se2.se.test_prioritisation.crossover.OrderCrossover;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.APLC;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.ShiftToBeginningMutation;
import de.uni_passau.fim.se2.se.test_prioritisation.parent_selection.TournamentSelection;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// LLM-generated, see LLM/10_genetic_algorithm.md
class SimpleGeneticAlgorithmTest {

    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    private static CountingFitness fitness() {
        return new CountingFitness(AlgorithmTestSupport::firstGene);
    }

    private static TestOrderGenerator generator(final int tests) {
        return new TestOrderGenerator(Randomness.random(), new ShiftToBeginningMutation(Randomness.random()), tests);
    }

    /**
     * The GA's own random: nextDouble() always answers the given value.
     */
    private static Random constantDraw(final double value) {
        final Random random = mock(Random.class);
        when(random.nextDouble()).thenReturn(value);
        return random;
    }

    /**
     * 20 orders of 21 tests; order i starts with test i followed by the other tests in ascending order, so the
     * fitness "first gene" of order i is i (all different, order 19 is the best, order 18 the second best).
     */
    private static List<TestOrder> distinctOrders(final Mutation<TestOrder> mutation) {
        final List<TestOrder> orders = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            final int[] positions = new int[21];
            positions[0] = i;
            int next = 0;
            for (int j = 1; j < 21; j++) {
                if (next == i) {
                    next++;
                }
                positions[j] = next++;
            }
            orders.add(new TestOrder(mutation, positions));
        }
        return orders;
    }

    /**
     * 20 orders [0,1,2] / [1,0,2] / [2,1,0] (cyclic) that all use the given mutation.
     */
    private static List<TestOrder> smallOrders(final Mutation<TestOrder> mutation) {
        final List<TestOrder> orders = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            switch (i % 3) {
                case 0 -> orders.add(new TestOrder(mutation, new int[]{0, 1, 2}));
                case 1 -> orders.add(new TestOrder(mutation, new int[]{1, 0, 2}));
                default -> orders.add(new TestOrder(mutation, new int[]{2, 1, 0}));
            }
        }
        return orders;
    }

    // ---------- budget ----------

    /**
     * The population has 20 individuals: budgets below 20 are used up by the initial population, a budget of
     * exactly 20 is the initial population, larger budgets continue with children (the 2 elites per generation are
     * copied and neither evaluated nor charged). Exactly the budget is evaluated and reported, never more.
     */
    @Test
    void evaluatesAndReportsExactlyTheBudget() {
        for (final int budget : new int[]{1, 5, 19, 20, 21, 25, 100, 1000}) {
            final CountingFitness fitness = fitness();
            final CountingStop stop = new CountingStop(budget);
            final CountingGenerator generator = new CountingGenerator(generator(6));

            final TestOrder result = new SimpleGeneticAlgorithm<>(
                    stop, generator, fitness, new CountingCrossover(), new CountingSelection(), Randomness.random())
                    .findSolution();

            assertEquals(budget, fitness.maximiseCalls, "evaluations for budget " + budget);
            assertEquals(budget, fitness.totalCalls(), "only maximise is used, budget " + budget);
            assertEquals(budget, stop.notified, "notifications for budget " + budget);
            assertEquals(1, stop.started, "search started for budget " + budget);
            assertEquals(Math.min(budget, 20), generator.calls, "generated individuals for budget " + budget);
            assertEquals(6, result.size());
            assertTrue(TestOrder.isValid(result.getPositions()));
        }
    }

    @Test
    void zeroBudgetReturnsAnUnevaluatedValidSolution() {
        final CountingFitness fitness = fitness();
        final CountingStop stop = new CountingStop(0);
        final CountingGenerator generator = new CountingGenerator(generator(6));

        final TestOrder result = new SimpleGeneticAlgorithm<>(
                stop, generator, fitness, new CountingCrossover(), new CountingSelection(), Randomness.random())
                .findSolution();

        assertEquals(0, fitness.totalCalls());
        assertEquals(0, stop.notified);
        assertEquals(1, stop.started);
        assertEquals(1, generator.calls);
        assertEquals(6, result.size());
        assertTrue(TestOrder.isValid(result.getPositions()));
    }

    // ---------- crossover probability ----------

    /**
     * Budget 25 = 20 initial individuals + 5 children. nextDouble() = 0.0 < 0.8: every child is created by a
     * crossover: selectParent twice per child (10 calls), 5 crossovers, 5 mutations of the crossover results,
     * 5 random draws.
     */
    @Test
    void alwaysCrossoverWhenTheDrawIsBelowTheCrossoverProbability() {
        final ScriptedMutation mutation = new ScriptedMutation(List.of(new int[]{0, 1, 2}));
        final CountingCrossover crossover = new CountingCrossover();
        final CountingSelection selection = new CountingSelection();
        final Random random = constantDraw(0.0);

        new SimpleGeneticAlgorithm<>(
                new CountingStop(25),
                new ScriptedGenerator(smallOrders(mutation)),
                fitness(),
                crossover,
                selection,
                random).findSolution();

        assertEquals(5, crossover.calls);
        assertEquals(10, selection.calls());
        assertEquals(5, mutation.calls());
        verify(random, times(5)).nextDouble();
        verifyNoMoreInteractions(random);
    }

    /**
     * nextDouble() = 0.99 >= 0.8: no crossover, a copy of one selected parent is mutated: selectParent once per
     * child (5 calls), no crossover, 5 mutations.
     */
    @Test
    void neverCrossoverWhenTheDrawIsAboveTheCrossoverProbability() {
        final ScriptedMutation mutation = new ScriptedMutation(List.of(new int[]{0, 1, 2}));
        final CountingCrossover crossover = new CountingCrossover();
        final CountingSelection selection = new CountingSelection();
        final Random random = constantDraw(0.99);

        new SimpleGeneticAlgorithm<>(
                new CountingStop(25),
                new ScriptedGenerator(smallOrders(mutation)),
                fitness(),
                crossover,
                selection,
                random).findSolution();

        assertEquals(0, crossover.calls);
        assertEquals(5, selection.calls());
        assertEquals(5, mutation.calls());
        verify(random, times(5)).nextDouble();
        verifyNoMoreInteractions(random);
    }

    /**
     * Boundary of the crossover probability 0.8: a draw of 0.79 crosses over, a draw of exactly 0.8 does not.
     */
    @Test
    void crossoverProbabilityBoundaryIsExclusive() {
        final CountingCrossover below = new CountingCrossover();
        new SimpleGeneticAlgorithm<>(
                new CountingStop(25),
                new ScriptedGenerator(smallOrders(new ScriptedMutation(List.of(new int[]{0, 1, 2})))),
                fitness(),
                below,
                new CountingSelection(),
                constantDraw(0.79)).findSolution();
        assertEquals(5, below.calls);

        final CountingCrossover equal = new CountingCrossover();
        new SimpleGeneticAlgorithm<>(
                new CountingStop(25),
                new ScriptedGenerator(smallOrders(new ScriptedMutation(List.of(new int[]{0, 1, 2})))),
                fitness(),
                equal,
                new CountingSelection(),
                constantDraw(0.8)).findSolution();
        assertEquals(0, equal.calls);
    }

    // ---------- elitism, populations ----------

    /**
     * Budget 39 = 20 initial + 18 children of the first generation + 1 child of the second generation.
     * The first generation has 2 elites (not evaluated) and 18 children, so the selection is called 18 times
     * on the initial population and the 19th call (first of generation 2) receives the next population, which
     * starts with deep copies of the two best individuals (orders 19 and 18) of the initial population.
     */
    @Test
    void elitesAreCopiedUnchangedAndAreNotEvaluatedAgain() {
        final List<TestOrder> originals = distinctOrders(new ShiftToBeginningMutation(Randomness.random()));
        final CountingSelection selection = new CountingSelection();
        final CountingFitness fitness = fitness();
        final CountingGenerator generator = new CountingGenerator(new ScriptedGenerator(originals));

        new SimpleGeneticAlgorithm<>(
                new CountingStop(39), generator, fitness, new CountingCrossover(), selection, constantDraw(0.99))
                .findSolution();

        assertEquals(39, fitness.maximiseCalls);
        assertEquals(20, generator.calls);
        assertEquals(19, selection.calls());

        final List<TestOrder> firstPool = selection.populations.get(0);
        assertEquals(20, firstPool.size());
        for (int i = 0; i < 20; i++) {
            assertSame(originals.get(i), firstPool.get(i));
        }
        final List<TestOrder> secondPool = selection.populations.get(18);
        assertEquals(20, secondPool.size());
        assertArrayEquals(originals.get(19).getPositions(), secondPool.get(0).getPositions());
        assertArrayEquals(originals.get(18).getPositions(), secondPool.get(1).getPositions());
        assertNotSame(originals.get(19), secondPool.get(0));
        assertNotSame(originals.get(18), secondPool.get(1));
    }

    @Test
    void theIndividualsOfThePopulationAreNeverModifiedInPlace() {
        final List<TestOrder> originals = distinctOrders(new ShiftToBeginningMutation(Randomness.random()));
        final List<int[]> snapshots = new ArrayList<>();
        for (final TestOrder original : originals) {
            snapshots.add(original.getPositions().clone());
        }

        new SimpleGeneticAlgorithm<>(
                new CountingStop(200),
                new ScriptedGenerator(originals),
                fitness(),
                new CountingCrossover(),
                new CountingSelection(),
                Randomness.random()).findSolution();

        for (int i = 0; i < originals.size(); i++) {
            assertArrayEquals(snapshots.get(i), originals.get(i).getPositions(), "order " + i);
        }
    }

    // ---------- result ----------

    /**
     * Budgets below or equal to the population size only evaluate the initial population; the fitness of order i is i,
     * so the best of the first {@code budget} individuals is order {@code budget - 1}.
     */
    @Test
    void returnsTheBestOfTheEvaluatedInitialPopulation() {
        for (final int budget : new int[]{1, 5, 20}) {
            final List<TestOrder> originals = distinctOrders(new ShiftToBeginningMutation(Randomness.random()));

            final TestOrder result = new SimpleGeneticAlgorithm<>(
                    new CountingStop(budget),
                    new ScriptedGenerator(originals),
                    fitness(),
                    new CountingCrossover(),
                    new CountingSelection(),
                    constantDraw(0.99)).findSolution();

            assertSame(originals.get(budget - 1), result, "budget " + budget);
        }
    }

    @Test
    void tieKeepsTheFirstIndividual() {
        final Mutation<TestOrder> mutation = new ShiftToBeginningMutation(Randomness.random());
        final List<TestOrder> originals = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            originals.add(new TestOrder(mutation, i % 2 == 0 ? new int[]{1, 0, 2} : new int[]{1, 2, 0}));
        }

        final TestOrder result = new SimpleGeneticAlgorithm<>(
                new CountingStop(20),
                new ScriptedGenerator(originals),
                fitness(),
                new CountingCrossover(),
                new CountingSelection(),
                constantDraw(0.99)).findSolution();

        assertSame(originals.get(0), result);
    }

    /**
     * Initial individuals all have fitness 0 ([0,1,2]); the scripted mutation turns the first child into [2,1,0]
     * (fitness 2), which is better than every initial individual and has to be returned.
     */
    @Test
    void returnsABetterChildEvenIfItIsTheLastEvaluatedIndividual() {
        final ScriptedMutation mutation = new ScriptedMutation(List.of(new int[]{2, 1, 0}));
        final List<TestOrder> originals = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            originals.add(new TestOrder(mutation, new int[]{0, 1, 2}));
        }

        final TestOrder result = new SimpleGeneticAlgorithm<>(
                new CountingStop(21),
                new ScriptedGenerator(originals),
                fitness(),
                new CountingCrossover(),
                new CountingSelection(),
                constantDraw(0.99)).findSolution();

        assertSame(mutation.outputs.get(0), result);
        assertArrayEquals(new int[]{2, 1, 0}, result.getPositions());
    }

    // ---------- repeatability ----------

    @Test
    void repeatedRunsAreIndependent() {
        final Mutation<TestOrder> mutation = new ShiftToBeginningMutation(Randomness.random());
        final TestOrder first = new TestOrder(mutation, new int[]{0, 1, 2});
        final TestOrder second = new TestOrder(mutation, new int[]{2, 1, 0});
        final CountingStop stop = new CountingStop(0);
        final SimpleGeneticAlgorithm<TestOrder> algorithm = new SimpleGeneticAlgorithm<>(
                stop,
                new ScriptedGenerator(List.of(first, second)),
                fitness(),
                new CountingCrossover(),
                new CountingSelection(),
                Randomness.random());

        assertSame(first, algorithm.findSolution());
        assertSame(second, algorithm.findSolution());
        assertEquals(2, stop.started);
    }

    @Test
    void everyRunGetsTheFullBudget() {
        final CountingFitness fitness = fitness();
        final CountingStop stop = new CountingStop(30);
        final SimpleGeneticAlgorithm<TestOrder> algorithm = new SimpleGeneticAlgorithm<>(
                stop, generator(6), fitness, new CountingCrossover(), new CountingSelection(), Randomness.random());

        for (int run = 1; run <= 3; run++) {
            algorithm.findSolution();
            assertEquals(30 * run, fitness.maximiseCalls);
            assertEquals(30 * run, stop.notified);
            assertEquals(run, stop.started);
        }
    }

    @Test
    void sameSeedGivesSameResultWithTheRealOperators() {
        final APLC aplc = new APLC(new boolean[][]{
                {true, false, false, false},
                {true, true, false, false},
                {false, true, true, false}
        });
        final SimpleGeneticAlgorithm<TestOrder> algorithm = new SimpleGeneticAlgorithm<>(
                new CountingStop(200),
                generator(3),
                aplc,
                new OrderCrossover(Randomness.random()),
                new TournamentSelection(aplc, Randomness.random()),
                Randomness.random());

        Randomness.random().setSeed(5);
        final int[] first = algorithm.findSolution().getPositions().clone();
        Randomness.random().setSeed(5);
        final int[] second = algorithm.findSolution().getPositions().clone();

        assertArrayEquals(first, second);
    }

    // ---------- construction ----------

    @Test
    void getStoppingConditionReturnsTheInjectedCondition() {
        final CountingStop stop = new CountingStop(1);
        final SimpleGeneticAlgorithm<TestOrder> algorithm = new SimpleGeneticAlgorithm<>(
                stop, generator(3), fitness(), new CountingCrossover(), new CountingSelection(), Randomness.random());
        assertSame(stop, algorithm.getStoppingCondition());
    }

    @Test
    void nullArgumentsThrowNullPointerException() {
        final CountingStop stop = new CountingStop(1);
        final TestOrderGenerator generator = generator(3);
        final CountingFitness fitness = fitness();
        final CountingCrossover crossover = new CountingCrossover();
        final CountingSelection selection = new CountingSelection();
        final Random random = Randomness.random();
        assertThrows(NullPointerException.class,
                () -> new SimpleGeneticAlgorithm<TestOrder>(null, generator, fitness, crossover, selection, random));
        assertThrows(NullPointerException.class,
                () -> new SimpleGeneticAlgorithm<TestOrder>(stop, null, fitness, crossover, selection, random));
        assertThrows(NullPointerException.class,
                () -> new SimpleGeneticAlgorithm<TestOrder>(stop, generator, null, crossover, selection, random));
        assertThrows(NullPointerException.class,
                () -> new SimpleGeneticAlgorithm<TestOrder>(stop, generator, fitness, null, selection, random));
        assertThrows(NullPointerException.class,
                () -> new SimpleGeneticAlgorithm<TestOrder>(stop, generator, fitness, crossover, null, random));
        assertThrows(NullPointerException.class,
                () -> new SimpleGeneticAlgorithm<TestOrder>(stop, generator, fitness, crossover, selection, null));
    }
}
