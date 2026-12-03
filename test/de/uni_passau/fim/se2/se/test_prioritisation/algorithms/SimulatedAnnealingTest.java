package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingEnergy;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingStop;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.ScriptedGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.ScriptedMutation;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.ShiftToBeginningMutation;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// LLM-generated, see LLM/09_simulated_annealing.md
class SimulatedAnnealingTest {

    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    /**
     * A non-trivial energy for random orders: sum of index * value.
     */
    private static double weighted(final TestOrder order) {
        final int[] positions = order.getPositions();
        double sum = 0.0;
        for (int i = 0; i < positions.length; i++) {
            sum += (double) i * positions[i];
        }
        return sum;
    }

    private static TestOrderGenerator generator(final int tests) {
        return new TestOrderGenerator(Randomness.random(), new ShiftToBeginningMutation(Randomness.random()), tests);
    }

    private static List<int[]> repeated(final int[] positions, final int times) {
        final List<int[]> list = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            list.add(positions);
        }
        return list;
    }

    // ---------- budget ----------

    /**
     * 20 tests, 19 degrees of freedom: a stage needs at least 12 * 19 = 228 evaluations, so the search cannot stop
     * early for budgets below 684 and uses exactly the budget. The warm-up (the start and 100 walk steps =
     * 101 evaluations of the energy) is not reported to the stopping condition.
     */
    @Test
    void reportsExactlyTheBudgetAndNotTheWarmUp() {
        for (final int budget : new int[]{0, 1, 2, 10, 50, 100}) {
            final CountingEnergy energy = new CountingEnergy(SimulatedAnnealingTest::weighted);
            final CountingStop stop = new CountingStop(budget);

            final TestOrder result =
                    new SimulatedAnnealing<>(stop, generator(20), energy, 19, Randomness.random()).findSolution();

            assertEquals(budget, stop.notified, "reported evaluations for budget " + budget);
            assertEquals(budget + 101, energy.minimiseCalls, "energy evaluations for budget " + budget);
            assertEquals(0, energy.otherCalls);
            assertEquals(1, stop.started);
            assertEquals(20, result.size());
            assertTrue(TestOrder.isValid(result.getPositions()));
        }
    }

    @Test
    void usesOnlyMinimiseOfTheEnergy() {
        final CountingEnergy energy = new CountingEnergy(SimulatedAnnealingTest::weighted);
        new SimulatedAnnealing<>(new CountingStop(30), generator(10), energy, 9, Randomness.random()).findSolution();
        assertEquals(0, energy.otherCalls);
        assertEquals(30 + 101, energy.minimiseCalls);
    }

    // ---------- constant energy: stagnation, no NaN, no hang ----------

    /**
     * Constant energy: meanDE = 0, so tau = MIN_TAU (> 0). Every mutant has dE = 0 and is accepted without drawing
     * a random number. A stage ends after 12 * max(1, dof) acceptances, no stage improves the best energy,
     * so the search stops after exactly 3 stages: 3 * 12 * max(1, dof) reported evaluations.
     * dof 0 -> 36, dof 1 -> 36, dof 2 -> 72, dof 3 -> 108. The result is the start (never strictly improved).
     */
    @Test
    void constantEnergyStopsAfterThreeStagnantStages() {
        final int[] degreesOfFreedom = {0, 1, 2, 3};
        final int[] expectedEvaluations = {36, 36, 72, 108};
        for (int i = 0; i < degreesOfFreedom.length; i++) {
            final Random random = mock(Random.class);
            final TestOrder start = new TestOrder(new ShiftToBeginningMutation(Randomness.random()), new int[]{0, 1, 2, 3});
            final CountingEnergy energy = new CountingEnergy(order -> 0.0);
            final CountingStop stop = new CountingStop(10_000);

            final TestOrder result = new SimulatedAnnealing<>(
                    stop, new ScriptedGenerator(List.of(start)), energy, degreesOfFreedom[i], random).findSolution();

            assertEquals(expectedEvaluations[i], stop.notified, "dof " + degreesOfFreedom[i]);
            assertEquals(expectedEvaluations[i] + 101, energy.minimiseCalls, "dof " + degreesOfFreedom[i]);
            assertSame(start, result);
            verifyNoInteractions(random);
        }
    }

    // ---------- acceptance ----------

    /**
     * Start c = [0,1,2] (energy = first gene = 0). Warm-up walk results alternate [1,0,2] (1), [0,1,2] (0), ...:
     * every step changes the energy by 1, so meanDE = 1 and tau = -1/ln(0.5) = 1/ln 2.
     * Main step 1: [2,0,1] (energy 2), a worsening by dE = 2, accepted with probability
     * exp(-2 ln 2) = 0.25: draws 0.0 and 0.24 accept, 0.26 and 0.999999 reject.
     * Main step 2: [0,2,1] (energy 0) is always accepted (better than the accepted mutant or equal to c) without
     * drawing a random number. Its input shows whether step 1 was accepted: the mutant (accepted) or c (rejected).
     * The best energy stays 0 (c), because the later energy 0 is not strictly better.
     */
    @Test
    void worseMutantIsAcceptedWithProbabilityExpMinusDeltaOverTau() {
        for (final double draw : new double[]{0.0, 0.24, 0.26, 0.999999}) {
            final boolean accepted = draw < 0.25;
            final List<int[]> results = new ArrayList<>();
            for (int i = 0; i < 100; i++) {
                results.add(i % 2 == 0 ? new int[]{1, 0, 2} : new int[]{0, 1, 2});
            }
            results.add(new int[]{2, 0, 1});
            results.add(new int[]{0, 2, 1});
            final ScriptedMutation mutation = new ScriptedMutation(results);
            final TestOrder start = new TestOrder(mutation, new int[]{0, 1, 2});
            final Random random = mock(Random.class);
            when(random.nextDouble()).thenReturn(draw);
            final CountingStop stop = new CountingStop(2);

            final TestOrder result = new SimulatedAnnealing<>(
                    stop,
                    new ScriptedGenerator(List.of(start)),
                    new CountingEnergy(AlgorithmTestSupport::firstGene),
                    2,
                    random).findSolution();

            assertSame(start, result, "draw " + draw);
            assertEquals(102, mutation.calls());
            assertSame(start, mutation.inputs.get(0));   // the warm-up walk starts at c
            assertSame(start, mutation.inputs.get(100)); // the main loop starts at c
            if (accepted) {
                assertSame(mutation.outputs.get(100), mutation.inputs.get(101), "accepted, draw " + draw);
            } else {
                assertSame(start, mutation.inputs.get(101), "rejected, draw " + draw);
            }
            verify(random, times(1)).nextDouble();
            assertEquals(2, stop.notified);
        }
    }

    /**
     * Start [2,0,1] (energy 2), flat warm-up (tau = MIN_TAU). Main steps: [1,0,2] (1, better), [1,2,0] (1, equal),
     * [0,1,2] (0, better). All are accepted and no random number is drawn; the best is the last mutant.
     */
    @Test
    void betterAndEqualMutantsAreAcceptedWithoutDrawingARandomNumber() {
        final List<int[]> results = repeated(new int[]{2, 0, 1}, 100);
        results.add(new int[]{1, 0, 2});
        results.add(new int[]{1, 2, 0});
        results.add(new int[]{0, 1, 2});
        final ScriptedMutation mutation = new ScriptedMutation(results);
        final TestOrder start = new TestOrder(mutation, new int[]{2, 0, 1});
        final Random random = mock(Random.class);
        final CountingEnergy energy = new CountingEnergy(AlgorithmTestSupport::firstGene);
        final CountingStop stop = new CountingStop(3);

        final TestOrder result = new SimulatedAnnealing<>(
                stop, new ScriptedGenerator(List.of(start)), energy, 2, random).findSolution();

        assertSame(mutation.outputs.get(102), result);
        assertSame(start, mutation.inputs.get(100));
        assertSame(mutation.outputs.get(100), mutation.inputs.get(101));
        assertSame(mutation.outputs.get(101), mutation.inputs.get(102));
        assertEquals(3, stop.notified);
        assertEquals(104, energy.minimiseCalls);
        verifyNoInteractions(random);
    }

    // ---------- stages ----------

    /**
     * dof 0 -> 12 acceptances per stage. Start [2,0,1] (energy 2), flat warm-up. Main results (all accepted):
     * stage 1: 12 x energy 2 -> no improvement (stagnant 1).
     * stage 2: 4 x energy 2, then 8 x energy 1: the first energy 1 (main step 16, output index 116) improves the best
     * -> stagnant reset to 0.
     * stages 3, 4, 5: energy 1 only -> stagnant 1, 2, 3 -> stop. Total 5 stages * 12 = 60 reported evaluations.
     * (Without the reset the search would have stopped after 36.) The best is the first energy-1 mutant.
     */
    @Test
    void improvementResetsTheStagnationCounter() {
        final List<int[]> results = repeated(new int[]{2, 0, 1}, 100);
        for (int i = 0; i < 16; i++) {
            results.add(new int[]{2, 0, 1});
        }
        for (int i = 0; i < 44; i++) {
            results.add(new int[]{1, 0, 2});
        }
        final ScriptedMutation mutation = new ScriptedMutation(results);
        final TestOrder start = new TestOrder(mutation, new int[]{2, 0, 1});
        final Random random = mock(Random.class);
        final CountingEnergy energy = new CountingEnergy(AlgorithmTestSupport::firstGene);
        final CountingStop stop = new CountingStop(10_000);

        final TestOrder result = new SimulatedAnnealing<>(
                stop, new ScriptedGenerator(List.of(start)), energy, 0, random).findSolution();

        assertEquals(60, stop.notified);
        assertEquals(160, mutation.calls());
        assertEquals(161, energy.minimiseCalls);
        assertSame(mutation.outputs.get(116), result);
        verifyNoInteractions(random);
    }

    // ---------- elitism ----------

    /**
     * The returned solution has the lowest energy of the start and all reported evaluations
     * (the warm-up walk is not a candidate).
     */
    @Test
    void returnsTheBestSolutionEverSeen() {
        Randomness.random().setSeed(42);
        final List<Double> recorded = new ArrayList<>();
        final CountingEnergy energy = new CountingEnergy(order -> {
            final double value = weighted(order);
            recorded.add(value);
            return value;
        });

        // 8 tests, 7 degrees of freedom: a stage needs at least 84 evaluations, so a budget of 200 cannot be
        // cut short by the stagnation rule (at least 3 * 84 = 252 evaluations)
        final TestOrder result = new SimulatedAnnealing<>(
                new CountingStop(200), generator(8), energy, 7, Randomness.random()).findSolution();

        assertEquals(301, recorded.size()); // start + 100 warm-up + 200 reported evaluations
        double minimum = recorded.get(0);
        for (int i = 101; i < recorded.size(); i++) {
            minimum = Math.min(minimum, recorded.get(i));
        }
        assertEquals(minimum, weighted(result), 0.0);
    }

    // ---------- repeatability ----------

    /**
     * Budget 0: the start is returned. Two runs with different scripted starts must return their own start
     * (nothing of the previous run leaks into the next).
     */
    @Test
    void repeatedRunsAreIndependent() {
        final TestOrder first = new TestOrder(new ShiftToBeginningMutation(Randomness.random()), new int[]{0, 1, 2});
        final TestOrder second = new TestOrder(new ShiftToBeginningMutation(Randomness.random()), new int[]{2, 1, 0});
        final CountingStop stop = new CountingStop(0);
        final SimulatedAnnealing<TestOrder> annealing = new SimulatedAnnealing<>(
                stop,
                new ScriptedGenerator(List.of(first, second)),
                new CountingEnergy(SimulatedAnnealingTest::weighted),
                2,
                Randomness.random());

        assertSame(first, annealing.findSolution());
        assertSame(second, annealing.findSolution());
        assertEquals(2, stop.started);
        assertEquals(0, stop.notified);
    }

    @Test
    void everyRunGetsTheFullBudget() {
        final CountingEnergy energy = new CountingEnergy(SimulatedAnnealingTest::weighted);
        final CountingStop stop = new CountingStop(50);
        final SimulatedAnnealing<TestOrder> annealing =
                new SimulatedAnnealing<>(stop, generator(20), energy, 19, Randomness.random());

        for (int run = 1; run <= 3; run++) {
            annealing.findSolution();
            assertEquals(50 * run, stop.notified);
            assertEquals(run, stop.started);
            assertEquals(151 * run, energy.minimiseCalls);
        }
    }

    @Test
    void sameSeedGivesSameResult() {
        final SimulatedAnnealing<TestOrder> annealing = new SimulatedAnnealing<>(
                new CountingStop(200), generator(10), new CountingEnergy(SimulatedAnnealingTest::weighted), 9,
                Randomness.random());

        Randomness.random().setSeed(5);
        final int[] first = annealing.findSolution().getPositions().clone();
        Randomness.random().setSeed(5);
        final int[] second = annealing.findSolution().getPositions().clone();

        assertArrayEquals(first, second);
    }

    // ---------- construction ----------

    @Test
    void getStoppingConditionReturnsTheInjectedCondition() {
        final CountingStop stop = new CountingStop(1);
        final SimulatedAnnealing<TestOrder> annealing = new SimulatedAnnealing<>(
                stop, generator(3), new CountingEnergy(SimulatedAnnealingTest::weighted), 2, Randomness.random());
        assertSame(stop, annealing.getStoppingCondition());
    }

    @Test
    void nullArgumentsThrowNullPointerException() {
        final CountingStop stop = new CountingStop(1);
        final TestOrderGenerator generator = generator(3);
        final CountingEnergy energy = new CountingEnergy(SimulatedAnnealingTest::weighted);
        final Random random = Randomness.random();
        assertThrows(NullPointerException.class, () -> new SimulatedAnnealing<TestOrder>(null, generator, energy, 2, random));
        assertThrows(NullPointerException.class, () -> new SimulatedAnnealing<TestOrder>(stop, null, energy, 2, random));
        assertThrows(NullPointerException.class, () -> new SimulatedAnnealing<TestOrder>(stop, generator, null, 2, random));
        assertThrows(NullPointerException.class, () -> new SimulatedAnnealing<TestOrder>(stop, generator, energy, 2, null));
    }

    @Test
    void negativeDegreesOfFreedomAreRejected() {
        final CountingStop stop = new CountingStop(1);
        final TestOrderGenerator generator = generator(3);
        final CountingEnergy energy = new CountingEnergy(SimulatedAnnealingTest::weighted);
        final Random random = Randomness.random();
        assertThrows(IllegalArgumentException.class,
                () -> new SimulatedAnnealing<TestOrder>(stop, generator, energy, -1, random));
        assertThrows(IllegalArgumentException.class,
                () -> new SimulatedAnnealing<TestOrder>(stop, generator, energy, Integer.MIN_VALUE, random));
    }

    @Test
    void zeroDegreesOfFreedomAreAcceptedAndGiveAValidSolution() {
        final TestOrder result = new SimulatedAnnealing<>(
                new CountingStop(5), generator(1), new CountingEnergy(SimulatedAnnealingTest::weighted), 0,
                Randomness.random()).findSolution();
        assertArrayEquals(new int[]{0}, result.getPositions());
    }
}
