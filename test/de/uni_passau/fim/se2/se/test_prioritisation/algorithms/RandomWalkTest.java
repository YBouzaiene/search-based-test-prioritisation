package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingFitness;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingStop;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.ScriptedGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.ScriptedMutation;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.ShiftToBeginningMutation;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// LLM-generated, see LLM/08_random_algorithms.md
class RandomWalkTest {

    private static final int[] BUDGETS = {0, 1, 2, 10, 100};

    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    private static CountingFitness fitness() {
        return new CountingFitness(AlgorithmTestSupport::firstGene);
    }

    /**
     * The scripted mutation answers [1,0,2], [2,1,0], [0,2,1], [1,0,2], [2,1,0], ... (cyclic). With the fitness
     * "first gene", the start [0,1,2] has fitness 0 and the consecutive steps have 1, 2, 0, 1, 2, ...
     */
    private static ScriptedMutation scriptedMutation() {
        return new ScriptedMutation(List.of(new int[]{1, 0, 2}, new int[]{2, 1, 0}, new int[]{0, 2, 1}));
    }

    // ---------- budget ----------

    @Test
    void evaluatesAndNotifiesExactlyOncePerBudgetUnit() {
        for (final int budget : BUDGETS) {
            final CountingFitness fitness = fitness();
            final CountingStop stop = new CountingStop(budget);
            final CountingGenerator generator = new CountingGenerator(new TestOrderGenerator(
                    Randomness.random(), new ShiftToBeginningMutation(Randomness.random()), 6));

            final TestOrder result = new RandomWalk<>(stop, generator, fitness).findSolution();

            assertEquals(budget, fitness.maximiseCalls, "evaluations for budget " + budget);
            assertEquals(budget, fitness.totalCalls(), "only maximise is used, budget " + budget);
            assertEquals(budget, stop.notified, "notifications for budget " + budget);
            assertEquals(1, stop.started, "search started for budget " + budget);
            assertEquals(1, generator.calls, "exactly one starting point for budget " + budget);
            assertEquals(6, result.size());
            assertTrue(TestOrder.isValid(result.getPositions()));
        }
    }

    /**
     * Budget 0: nothing is evaluated, no step is taken and the (unevaluated) starting point is returned.
     */
    @Test
    void zeroBudgetReturnsTheStartingPointUnevaluated() {
        final ScriptedMutation mutation = scriptedMutation();
        final TestOrder start = new TestOrder(mutation, new int[]{0, 1, 2});
        final CountingFitness fitness = fitness();
        final CountingStop stop = new CountingStop(0);
        final ScriptedGenerator generator = new ScriptedGenerator(List.of(start));

        final TestOrder result = new RandomWalk<>(stop, generator, fitness).findSolution();

        assertSame(start, result);
        assertEquals(0, fitness.totalCalls());
        assertEquals(0, stop.notified);
        assertEquals(1, stop.started);
        assertEquals(0, mutation.calls());
        assertEquals(1, generator.calls);
    }

    /**
     * Budget 1: the starting point is evaluated (1 evaluation), no step is taken.
     */
    @Test
    void budgetOneEvaluatesOnlyTheStartingPoint() {
        final ScriptedMutation mutation = scriptedMutation();
        final TestOrder start = new TestOrder(mutation, new int[]{0, 1, 2});
        final CountingFitness fitness = fitness();
        final CountingStop stop = new CountingStop(1);

        final TestOrder result = new RandomWalk<>(stop, new ScriptedGenerator(List.of(start)), fitness).findSolution();

        assertSame(start, result);
        assertEquals(1, fitness.maximiseCalls);
        assertEquals(1, stop.notified);
        assertEquals(0, mutation.calls());
    }

    // ---------- walk ----------

    /**
     * Budget 2: start (0), one step to [1,0,2] (1) which is better -> returned. 2 evaluations, 1 mutation.
     */
    @Test
    void budgetTwoTakesOneStepAndReturnsTheBetterMutant() {
        final ScriptedMutation mutation = scriptedMutation();
        final TestOrder start = new TestOrder(mutation, new int[]{0, 1, 2});
        final CountingFitness fitness = fitness();

        final TestOrder result =
                new RandomWalk<>(new CountingStop(2), new ScriptedGenerator(List.of(start)), fitness).findSolution();

        assertSame(mutation.outputs.get(0), result);
        assertArrayEquals(new int[]{1, 0, 2}, result.getPositions());
        assertEquals(2, fitness.maximiseCalls);
        assertEquals(1, mutation.calls());
        assertSame(start, mutation.inputs.get(0));
    }

    /**
     * Budget 4: evaluations of start (0), [1,0,2] (1), [2,1,0] (2), [0,2,1] (0) -> the best is the second step.
     * The third step is worse than the best but the walk moves to it anyway.
     */
    @Test
    void returnsTheBestConfigurationSeenDuringTheWalk() {
        final ScriptedMutation mutation = scriptedMutation();
        final TestOrder start = new TestOrder(mutation, new int[]{0, 1, 2});
        final CountingFitness fitness = fitness();

        final TestOrder result =
                new RandomWalk<>(new CountingStop(4), new ScriptedGenerator(List.of(start)), fitness).findSolution();

        assertSame(mutation.outputs.get(1), result);
        assertArrayEquals(new int[]{2, 1, 0}, result.getPositions());
        assertEquals(4, fitness.maximiseCalls);
        assertEquals(3, mutation.calls());
    }

    /**
     * Budget 6: 6 evaluations (start + 5 steps), 5 mutations. Every step is applied to the previous mutant
     * (the walk always moves, also to worse configurations): inputs[0] = start, inputs[i] = outputs[i-1].
     * Step 5 yields [2,1,0] again (fitness 2, equal to the best of step 2): strict improvement keeps step 2.
     */
    @Test
    void alwaysMovesToTheMutantAndKeepsTheFirstOfEquallyGoodConfigurations() {
        final ScriptedMutation mutation = scriptedMutation();
        final TestOrder start = new TestOrder(mutation, new int[]{0, 1, 2});
        final CountingFitness fitness = fitness();

        final TestOrder result =
                new RandomWalk<>(new CountingStop(6), new ScriptedGenerator(List.of(start)), fitness).findSolution();

        assertEquals(6, fitness.maximiseCalls);
        assertEquals(5, mutation.calls());
        assertSame(start, mutation.inputs.get(0));
        for (int i = 1; i < mutation.calls(); i++) {
            assertSame(mutation.outputs.get(i - 1), mutation.inputs.get(i), "input of step " + (i + 1));
        }
        assertSame(mutation.outputs.get(1), result);
        assertNotSame(mutation.outputs.get(4), result);
    }

    @Test
    void numberOfStepsIsBudgetMinusOne() {
        for (final int budget : new int[]{1, 2, 3, 10, 25}) {
            final ScriptedMutation mutation = scriptedMutation();
            final TestOrder start = new TestOrder(mutation, new int[]{0, 1, 2});
            new RandomWalk<>(new CountingStop(budget), new ScriptedGenerator(List.of(start)), fitness()).findSolution();
            assertEquals(budget - 1, mutation.calls(), "steps for budget " + budget);
        }
    }

    @Test
    void findsAnOptimalSolutionOnASmallProblemWithEnoughBudget() {
        Randomness.random().setSeed(11);
        final TestOrder result = new RandomWalk<>(
                new CountingStop(200),
                new TestOrderGenerator(Randomness.random(), new ShiftToBeginningMutation(Randomness.random()), 3),
                fitness()).findSolution();
        assertEquals(2, result.getPositions()[0]); // fitness is the first gene, the maximum is 2
    }

    // ---------- repeatability ----------

    /**
     * Budget 1, two scripted starting points S1=[2,0,1] (fitness 2) and S2=[0,1,2] (fitness 0).
     * Run 2 starts at S2 and must return it (not the better S1 of the previous run).
     */
    @Test
    void repeatedRunsAreIndependent() {
        final ScriptedMutation mutation = scriptedMutation();
        final TestOrder s1 = new TestOrder(mutation, new int[]{2, 0, 1});
        final TestOrder s2 = new TestOrder(mutation, new int[]{0, 1, 2});
        final CountingStop stop = new CountingStop(1);
        final RandomWalk<TestOrder> walk =
                new RandomWalk<>(stop, new ScriptedGenerator(List.of(s1, s2)), fitness());

        assertSame(s1, walk.findSolution());
        assertSame(s2, walk.findSolution());
        assertEquals(2, stop.started);
        assertEquals(2, stop.notified);
    }

    @Test
    void everyRunGetsTheFullBudget() {
        final CountingStop stop = new CountingStop(10);
        final CountingFitness fitness = fitness();
        final RandomWalk<TestOrder> walk = new RandomWalk<>(stop, new TestOrderGenerator(
                Randomness.random(), new ShiftToBeginningMutation(Randomness.random()), 5), fitness);

        for (int run = 1; run <= 3; run++) {
            walk.findSolution();
            assertEquals(10 * run, fitness.maximiseCalls);
            assertEquals(10 * run, stop.notified);
            assertEquals(run, stop.started);
        }
    }

    @Test
    void sameSeedGivesSameResult() {
        final RandomWalk<TestOrder> walk = new RandomWalk<>(new CountingStop(30), new TestOrderGenerator(
                Randomness.random(), new ShiftToBeginningMutation(Randomness.random()), 8), fitness());

        Randomness.random().setSeed(5);
        final int[] first = walk.findSolution().getPositions().clone();
        Randomness.random().setSeed(5);
        final int[] second = walk.findSolution().getPositions().clone();

        assertArrayEquals(first, second);
    }

    // ---------- construction ----------

    @Test
    void getStoppingConditionReturnsTheInjectedCondition() {
        final CountingStop stop = new CountingStop(3);
        final RandomWalk<TestOrder> walk = new RandomWalk<>(
                stop, new ScriptedGenerator(List.of(AlgorithmTestSupport.order(0, 1))), fitness());
        assertSame(stop, walk.getStoppingCondition());
    }

    @Test
    void nullArgumentsThrowNullPointerException() {
        final CountingStop stop = new CountingStop(1);
        final ScriptedGenerator generator = new ScriptedGenerator(List.of(AlgorithmTestSupport.order(0)));
        final CountingFitness fitness = fitness();
        assertThrows(NullPointerException.class, () -> new RandomWalk<TestOrder>(null, generator, fitness));
        assertThrows(NullPointerException.class, () -> new RandomWalk<TestOrder>(stop, null, fitness));
        assertThrows(NullPointerException.class, () -> new RandomWalk<TestOrder>(stop, generator, null));
    }
}
