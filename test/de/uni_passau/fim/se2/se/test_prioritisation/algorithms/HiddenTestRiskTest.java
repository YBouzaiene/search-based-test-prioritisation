package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.algorithms.AlgorithmTestSupport.CountingStop;
import de.uni_passau.fim.se2.se.test_prioritisation.crossover.OrderCrossover;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.APLC;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.ShiftToBeginningMutation;
import de.uni_passau.fim.se2.se.test_prioritisation.parent_selection.TournamentSelection;
import de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions.StoppingCondition;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.AlgorithmBuilder;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Utils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.ThrowingSupplier;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Risk checks for situations that hidden tests are likely to exercise: edge budgets, repeated runs, tiny and degenerate
 * problems, a larger synthetic instance and run time. All randomness comes from the seeded {@link Randomness}.
 */
// LLM-generated, see LLM/11_risk_checks.md
class HiddenTestRiskTest {

    private static final Duration TINY_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration LARGE_TIMEOUT = Duration.ofSeconds(10);

    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    // ---------- helpers ----------

    private static boolean[][] liftMatrix() throws IOException {
        return Utils.parseCoverageMatrix(new File("coverage_matrices/Lift.txt"));
    }

    /**
     * Builds an algorithm like {@link AlgorithmBuilder} does, but with the given (counting) stopping condition.
     */
    private static SearchAlgorithm<TestOrder> wire(
            final SearchAlgorithmType type, final StoppingCondition stop, final boolean[][] matrix) {
        final Random random = Randomness.random();
        final Mutation<TestOrder> mutation = new ShiftToBeginningMutation(random);
        final TestOrderGenerator generator = new TestOrderGenerator(random, mutation, matrix.length);
        final APLC aplc = new APLC(matrix);
        return switch (type) {
            case RANDOM_SEARCH -> new RandomSearch<>(stop, generator, aplc);
            case RANDOM_WALK -> new RandomWalk<>(stop, generator, aplc);
            case SIMULATED_ANNEALING -> new SimulatedAnnealing<>(
                    stop, generator, aplc, Utils.degreesOfFreedom(matrix.length), random);
            case SIMPLE_GENETIC_ALGORITHM -> new SimpleGeneticAlgorithm<>(
                    stop, generator, aplc, new OrderCrossover(random), new TournamentSelection(aplc, random), random);
        };
    }

    /**
     * Runs the algorithm in a separate thread and fails if it does not finish within the timeout. (A typed variable is
     * used so that the overload of {@code assertTimeoutPreemptively} is unambiguous.)
     */
    private static TestOrder runWithTimeout(
            final Duration timeout, final SearchAlgorithm<TestOrder> algorithm, final String message) {
        final ThrowingSupplier<TestOrder> task = algorithm::findSolution;
        return assertTimeoutPreemptively(timeout, task, message);
    }

    private static void assertValid(final TestOrder order, final int tests, final String message) {
        assertNotNull(order, message);
        assertEquals(tests, order.size(), message);
        assertTrue(TestOrder.isValid(order.getPositions()), message);
    }

    /**
     * Random matrix: every line is covered by a random subset of 1..10 tests (at most the number of tests).
     */
    private static boolean[][] synthetic(final int tests, final int lines, final long seed) {
        Randomness.random().setSeed(seed);
        final boolean[][] matrix = new boolean[tests][lines];
        for (int line = 0; line < lines; line++) {
            final int covering = 1 + Randomness.random().nextInt(Math.min(10, tests));
            int placed = 0;
            while (placed < covering) {
                final int test = Randomness.random().nextInt(tests);
                if (!matrix[test][line]) {
                    matrix[test][line] = true;
                    placed++;
                }
            }
        }
        return matrix;
    }

    /**
     * Mean APLC over {@code runs} runs of an algorithm built by the production builder; the same seed is used
     * for every algorithm.
     */
    private static double meanAplc(
            final SearchAlgorithmType type, final boolean[][] matrix, final int budget, final int runs, final long seed) {
        Randomness.random().setSeed(seed);
        final SearchAlgorithm<TestOrder> algorithm =
                AlgorithmBuilder.build(type, budget, matrix, Randomness.random());
        final APLC aplc = new APLC(matrix);
        double sum = 0.0;
        for (int run = 0; run < runs; run++) {
            final TestOrder solution = algorithm.findSolution();
            assertValid(solution, matrix.length, type + " run " + run);
            final double value = aplc.applyAsDouble(solution);
            assertFalse(Double.isNaN(value), type + " produced NaN");
            assertTrue(value >= 0.0 && value <= 1.0, type + " value out of [0,1]: " + value);
            sum += value;
        }
        return sum / runs;
    }

    // ---------- 1. edge budgets ----------

    /**
     * Budgets 0..3 on Lift: the builder-built algorithms return valid orders, and with a counting stopping
     * condition the number of reported evaluations never exceeds the budget (RS, RW and GA use it exactly).
     */
    @Test
    void edgeBudgetsGiveValidSolutionsAndNeverExceedTheBudget() throws IOException {
        final boolean[][] lift = liftMatrix();
        for (final SearchAlgorithmType type : SearchAlgorithmType.values()) {
            for (int budget = 0; budget <= 3; budget++) {
                final String message = type + " with budget " + budget;

                final TestOrder built = AlgorithmBuilder.build(type, budget, lift, Randomness.random()).findSolution();
                assertValid(built, lift.length, message + " (builder)");

                final CountingStop stop = new CountingStop(budget);
                final TestOrder wired = wire(type, stop, lift).findSolution();
                assertValid(wired, lift.length, message + " (counting)");
                assertTrue(stop.notified <= budget, message + ": reported " + stop.notified);
                assertEquals(1, stop.started, message);
                if (type != SearchAlgorithmType.SIMULATED_ANNEALING) {
                    assertEquals(budget, stop.notified, message);
                }
            }
        }
    }

    // ---------- 2. repeatability ----------

    /**
     * Three consecutive runs on the same instance: valid results, and every run starts with a fresh budget:
     * each run reports exactly 50 evaluations (on Lift, 32 tests, SA cannot stop early with such a budget).
     */
    @Test
    void repeatedRunsOnTheSameInstanceAreValidAndGetAFreshBudget() throws IOException {
        final boolean[][] lift = liftMatrix();
        for (final SearchAlgorithmType type : SearchAlgorithmType.values()) {
            final CountingStop stop = new CountingStop(50);
            final SearchAlgorithm<TestOrder> counted = wire(type, stop, lift);
            final SearchAlgorithm<TestOrder> built = AlgorithmBuilder.build(type, 50, lift, Randomness.random());

            for (int run = 1; run <= 3; run++) {
                final String message = type + " run " + run;
                assertValid(counted.findSolution(), lift.length, message + " (counting)");
                assertEquals(50 * run, stop.notified, message);
                assertEquals(run, stop.started, message);

                assertValid(built.findSolution(), lift.length, message + " (builder)");
                assertEquals(1.0, built.getProgress(), 0.0, message + ": budget used up again");
            }
        }
    }

    // ---------- 3. tiny problems ----------

    @Test
    void tinyProblemsAreSolvedWithoutExceptionOrHang() {
        final List<boolean[][]> matrices = List.of(
                new boolean[][]{{true, false, true}},
                new boolean[][]{{true, false}, {false, true}},
                new boolean[][]{
                        {true, false, false, false},
                        {true, true, false, false},
                        {false, true, true, false}});
        for (final boolean[][] matrix : matrices) {
            for (final SearchAlgorithmType type : SearchAlgorithmType.values()) {
                final String message = type + " on " + matrix.length + " test(s)";
                final CountingStop stop = new CountingStop(100);

                final TestOrder result = runWithTimeout(TINY_TIMEOUT, wire(type, stop, matrix), message);

                assertValid(result, matrix.length, message);
                assertTrue(stop.notified <= 100, message);
                final double aplc = new APLC(matrix).applyAsDouble(result);
                assertTrue(aplc >= 0.0 && aplc <= 1.0, message + ": " + aplc);
            }
        }
    }

    // ---------- 4. uncovered lines ----------

    @Test
    void matricesWithUncoveredLinesGiveValidResultsWithoutNaN() {
        final List<boolean[][]> matrices = List.of(
                // all-false last column
                new boolean[][]{
                        {true, false, false, false},
                        {true, true, false, false},
                        {false, true, true, false}},
                // all-false columns in the middle and at the end
                new boolean[][]{
                        {true, false, false, false, false},
                        {true, false, true, false, false},
                        {false, false, true, true, false}},
                // entirely false
                new boolean[][]{
                        {false, false, false, false, false},
                        {false, false, false, false, false},
                        {false, false, false, false, false},
                        {false, false, false, false, false}},
                // entirely false, single test
                new boolean[][]{{false, false}});
        for (final boolean[][] matrix : matrices) {
            for (final SearchAlgorithmType type : SearchAlgorithmType.values()) {
                final String message = type + " on a matrix with " + matrix.length + " tests";
                final CountingStop stop = new CountingStop(200);

                final TestOrder result = runWithTimeout(TINY_TIMEOUT, wire(type, stop, matrix), message);

                assertValid(result, matrix.length, message);
                final APLC aplc = new APLC(matrix);
                final double maximised = aplc.maximise(result);
                final double minimised = aplc.minimise(result);
                assertFalse(Double.isNaN(maximised), message);
                assertFalse(Double.isNaN(minimised), message);
                assertTrue(maximised >= 0.0 && maximised <= 1.0, message + ": " + maximised);
                assertEquals(1.0, maximised + minimised, 1e-12, message);
            }
        }
    }

    // ---------- 5. larger synthetic instance ----------

    /**
     * 100 tests x 300 lines, each line covered by 1..10 random tests (fixed seed), budget 1000, 10 seeded runs
     * per algorithm. The four means are printed; only loose sanity is asserted.
     */
    @Test
    void syntheticInstanceMeansAreSane() {
        final boolean[][] matrix = synthetic(100, 300, 1234);
        final long seed = 99;

        final double rs = meanAplc(SearchAlgorithmType.RANDOM_SEARCH, matrix, 1000, 10, seed);
        final double rw = meanAplc(SearchAlgorithmType.RANDOM_WALK, matrix, 1000, 10, seed);
        final double sa = meanAplc(SearchAlgorithmType.SIMULATED_ANNEALING, matrix, 1000, 10, seed);
        final double ga = meanAplc(SearchAlgorithmType.SIMPLE_GENETIC_ALGORITHM, matrix, 1000, 10, seed);

        System.out.println(String.format(Locale.ROOT,
                "[HiddenTestRiskTest] synthetic 100x300, budget 1000, 10 runs, mean APLC: RS=%.4f RW=%.4f SA=%.4f GA=%.4f",
                rs, rw, sa, ga));

        for (final double mean : new double[]{rs, rw, sa, ga}) {
            assertTrue(mean >= 0.0 && mean <= 1.0, "mean out of [0,1]: " + mean);
        }
        assertTrue(ga >= rs, "GA mean " + ga + " < RS mean " + rs);
    }

    // ---------- 6. timing ----------

    @Test
    void largeInstanceFinishesQuicklyForEveryAlgorithm() {
        final boolean[][] matrix = synthetic(200, 1000, 4321);
        for (final SearchAlgorithmType type : SearchAlgorithmType.values()) {
            Randomness.random().setSeed(7);
            final SearchAlgorithm<TestOrder> algorithm =
                    AlgorithmBuilder.build(type, 1000, matrix, Randomness.random());

            final long start = System.nanoTime();
            final TestOrder result = runWithTimeout(LARGE_TIMEOUT, algorithm, type.name());
            final double seconds = (System.nanoTime() - start) / 1e9;

            System.out.println(String.format(Locale.ROOT,
                    "[HiddenTestRiskTest] 200x1000, budget 1000, %s: %.3f s", type, seconds));
            assertValid(result, matrix.length, type.name());
            assertTrue(seconds < 10.0, type + " took " + seconds + " s");
        }
    }
}
