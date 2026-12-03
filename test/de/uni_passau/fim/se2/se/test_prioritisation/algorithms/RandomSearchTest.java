package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingFitness;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingStop;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.ScriptedGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.mockMutation;
import static de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.order;
import static org.junit.jupiter.api.Assertions.*;

// LLM-generated, see LLM/08_random_algorithms.md
class RandomSearchTest {

    private static final int[] BUDGETS = {0, 1, 2, 10, 100};

    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    private static CountingFitness fitness() {
        return new CountingFitness(AlgorithmTestSupport::firstGene);
    }

    // ---------- budget ----------

    @Test
    void evaluatesAndNotifiesExactlyOncePerBudgetUnit() {
        for (final int budget : BUDGETS) {
            final CountingFitness fitness = fitness();
            final CountingStop stop = new CountingStop(budget);
            final CountingGenerator generator =
                    new CountingGenerator(new TestOrderGenerator(Randomness.random(), mockMutation(), 6));

            final TestOrder result = new RandomSearch<>(stop, generator, fitness).findSolution();

            assertEquals(budget, fitness.maximiseCalls, "evaluations for budget " + budget);
            assertEquals(budget, fitness.totalCalls(), "only maximise is used, budget " + budget);
            assertEquals(budget, stop.notified, "notifications for budget " + budget);
            assertEquals(1, stop.started, "search started for budget " + budget);
            assertEquals(budget == 0 ? 1 : budget, generator.calls, "generated solutions for budget " + budget);
            assertEquals(6, result.size());
            assertTrue(TestOrder.isValid(result.getPositions()));
        }
    }

    /**
     * Budget 0: the stopping condition requests a stop immediately, so nothing is evaluated and the first
     * generated solution is returned.
     */
    @Test
    void zeroBudgetReturnsTheFirstGeneratedSolutionUnevaluated() {
        final TestOrder first = order(1, 0, 2);
        final ScriptedGenerator generator = new ScriptedGenerator(List.of(first, order(2, 0, 1)));
        final CountingFitness fitness = fitness();
        final CountingStop stop = new CountingStop(0);

        final TestOrder result = new RandomSearch<>(stop, generator, fitness).findSolution();

        assertSame(first, result);
        assertEquals(0, fitness.totalCalls());
        assertEquals(0, stop.notified);
        assertEquals(1, stop.started);
        assertEquals(1, generator.calls);
    }

    // ---------- best of the sampled solutions ----------

    /**
     * Scripted samples A=[0,1,2] (fitness 0), B=[2,0,1] (2), C=[1,2,0] (1), D=[0,2,1] (0), cyclic.
     * Budget 1: sampled A -> A. Budget 2: A, B -> B. Budget 3: A, B, C -> B. Budget 4: A, B, C, D -> B.
     * Budget 6: A, B, C, D, A, B -> B (the first of the equally good B's, which is the same object).
     */
    @Test
    void returnsTheBestOfTheSampledSolutions() {
        final TestOrder a = order(0, 1, 2);
        final TestOrder b = order(2, 0, 1);
        final TestOrder c = order(1, 2, 0);
        final TestOrder d = order(0, 2, 1);
        final int[] budgets = {1, 2, 3, 4, 6};
        final TestOrder[] expected = {a, b, b, b, b};

        for (int i = 0; i < budgets.length; i++) {
            final ScriptedGenerator generator = new ScriptedGenerator(List.of(a, b, c, d));
            final TestOrder result = new RandomSearch<>(new CountingStop(budgets[i]), generator, fitness()).findSolution();
            assertSame(expected[i], result, "budget " + budgets[i]);
            assertEquals(budgets[i], generator.calls);
        }
    }

    /**
     * X=[1,0,2] and Y=[1,2,0] both have fitness 1. With strict improvement the first sampled one is kept.
     */
    @Test
    void tieKeepsTheFirstSampledSolution() {
        final TestOrder x = order(1, 0, 2);
        final TestOrder y = order(1, 2, 0);
        final TestOrder result =
                new RandomSearch<>(new CountingStop(2), new ScriptedGenerator(List.of(x, y)), fitness()).findSolution();
        assertSame(x, result);
    }

    @Test
    void worseLaterSamplesDoNotReplaceTheBest() {
        final TestOrder best = order(2, 0, 1);
        final TestOrder result = new RandomSearch<>(
                new CountingStop(3),
                new ScriptedGenerator(List.of(best, order(1, 0, 2), order(0, 1, 2))),
                fitness()).findSolution();
        assertSame(best, result);
    }

    @Test
    void findsAnOptimalSolutionOnASmallProblemWithEnoughBudget() {
        Randomness.random().setSeed(3);
        final TestOrder result = new RandomSearch<>(
                new CountingStop(100),
                new TestOrderGenerator(Randomness.random(), mockMutation(), 3),
                fitness()).findSolution();
        assertEquals(2, result.getPositions()[0]); // fitness is the first gene, the maximum is 2
    }

    // ---------- repeatability ----------

    /**
     * Budget 1, scripted samples H=[2,0,1] (fitness 2), L1=[0,1,2] (0), L2=[0,2,1] (0).
     * Run 1 samples H, run 2 samples L1 and must return L1 (not the best of the previous run H), run 3 returns L2.
     */
    @Test
    void repeatedRunsAreIndependent() {
        final TestOrder high = order(2, 0, 1);
        final TestOrder low1 = order(0, 1, 2);
        final TestOrder low2 = order(0, 2, 1);
        final CountingStop stop = new CountingStop(1);
        final CountingFitness fitness = fitness();
        final RandomSearch<TestOrder> search =
                new RandomSearch<>(stop, new ScriptedGenerator(List.of(high, low1, low2)), fitness);

        assertSame(high, search.findSolution());
        assertSame(low1, search.findSolution());
        assertSame(low2, search.findSolution());
        assertEquals(3, stop.started);
        assertEquals(3, stop.notified);
        assertEquals(3, fitness.maximiseCalls);
    }

    @Test
    void everyRunGetsTheFullBudget() {
        final CountingStop stop = new CountingStop(10);
        final CountingFitness fitness = fitness();
        final RandomSearch<TestOrder> search = new RandomSearch<>(
                stop, new TestOrderGenerator(Randomness.random(), mockMutation(), 5), fitness);

        for (int run = 1; run <= 3; run++) {
            search.findSolution();
            assertEquals(10 * run, fitness.maximiseCalls);
            assertEquals(10 * run, stop.notified);
            assertEquals(run, stop.started);
        }
        assertEquals(1.0, search.getProgress(), 0.0);
    }

    @Test
    void sameSeedGivesSameResult() {
        final RandomSearch<TestOrder> search = new RandomSearch<>(
                new CountingStop(20), new TestOrderGenerator(Randomness.random(), mockMutation(), 8), fitness());

        Randomness.random().setSeed(5);
        final int[] first = search.findSolution().getPositions().clone();
        Randomness.random().setSeed(5);
        final int[] second = search.findSolution().getPositions().clone();

        assertArrayEquals(first, second);
    }

    // ---------- construction ----------

    @Test
    void getStoppingConditionReturnsTheInjectedCondition() {
        final CountingStop stop = new CountingStop(3);
        final RandomSearch<TestOrder> search = new RandomSearch<>(
                stop, new ScriptedGenerator(List.of(order(0, 1))), fitness());
        assertSame(stop, search.getStoppingCondition());
    }

    @Test
    void nullArgumentsThrowNullPointerException() {
        final CountingStop stop = new CountingStop(1);
        final ScriptedGenerator generator = new ScriptedGenerator(List.of(order(0)));
        final CountingFitness fitness = fitness();
        assertThrows(NullPointerException.class, () -> new RandomSearch<TestOrder>(null, generator, fitness));
        assertThrows(NullPointerException.class, () -> new RandomSearch<TestOrder>(stop, null, fitness));
        assertThrows(NullPointerException.class, () -> new RandomSearch<TestOrder>(stop, generator, null));
    }
}
