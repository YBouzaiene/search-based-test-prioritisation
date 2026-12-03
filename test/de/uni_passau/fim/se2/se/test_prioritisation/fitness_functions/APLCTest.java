package de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Utils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

// LLM-generated, see LLM/05_aplc.md
class APLCTest {

    private static final double DELTA = 1e-12;

    @SuppressWarnings("unchecked")
    private static Mutation<TestOrder> mutation() {
        return mock(Mutation.class);
    }

    private static TestOrder order(final int... positions) {
        return new TestOrder(mutation(), positions);
    }

    /**
     * 3 tests x 4 lines; line 3 is covered by no test.
     * <pre>
     *        l0     l1     l2     l3
     *  t0    T      F      F      F
     *  t1    T      T      F      F
     *  t2    F      T      T      F
     * </pre>
     * Covered lines: l0 (t0, t1), l1 (t1, t2), l2 (t2) -> n = 3, m = 3.
     */
    private static boolean[][] matrixA() {
        return new boolean[][]{
                {true, false, false, false},
                {true, true, false, false},
                {false, true, true, false}
        };
    }

    /**
     * 2 tests x 3 lines. t0 covers everything, t1 only l0 -> n = 2, m = 3 (not square).
     */
    private static boolean[][] matrixB() {
        return new boolean[][]{
                {true, true, true},
                {true, false, false}
        };
    }

    /**
     * The global source of randomness cannot be restored exactly, so it is re-seeded with a fresh value
     * after every test to not leak a fixed seed into other tests.
     */
    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    // ---------- hand-computed values, matrix A ----------

    /**
     * Order [0,1,2]: position of t0 = 1, t1 = 2, t2 = 3 (1-based).
     * l0: first covering test t0 -> TL = 1. l1: t1 (2) before t2 (3) -> TL = 2. l2: t2 -> TL = 3.
     * sum = 6; APLC = 1 - 6/9 + 1/6 = 3/6 = 0.5.
     */
    @Test
    void identityOrderOfMatrixA() {
        assertEquals(0.5, new APLC(matrixA()).applyAsDouble(order(0, 1, 2)), DELTA);
    }

    /**
     * Order [2,1,0]: t2 = 1, t1 = 2, t0 = 3.
     * l0: t1 (2) before t0 (3) -> TL = 2. l1: t2 (1) -> TL = 1. l2: t2 -> TL = 1.
     * sum = 4; APLC = 1 - 4/9 + 1/6 = 13/18.
     */
    @Test
    void reversedOrderOfMatrixA() {
        assertEquals(13.0 / 18.0, new APLC(matrixA()).applyAsDouble(order(2, 1, 0)), DELTA);
    }

    /**
     * Order [1,0,2]: t1 = 1, t0 = 2, t2 = 3.
     * l0: t1 -> 1. l1: t1 -> 1. l2: t2 -> 3. sum = 5; APLC = 1 - 5/9 + 1/6 = 11/18.
     */
    @Test
    void orderOneZeroTwoOfMatrixA() {
        assertEquals(11.0 / 18.0, new APLC(matrixA()).applyAsDouble(order(1, 0, 2)), DELTA);
    }

    /**
     * Order [0,2,1]: t0 = 1, t2 = 2, t1 = 3.
     * l0: t0 -> 1. l1: t2 (2) before t1 (3) -> 2. l2: t2 -> 2. sum = 5; APLC = 11/18.
     */
    @Test
    void orderZeroTwoOneOfMatrixA() {
        assertEquals(11.0 / 18.0, new APLC(matrixA()).applyAsDouble(order(0, 2, 1)), DELTA);
    }

    /**
     * Order [2,0,1]: t2 = 1, t0 = 2, t1 = 3.
     * l0: t0 (2) before t1 (3) -> 2. l1: t2 -> 1. l2: t2 -> 1. sum = 4; APLC = 13/18.
     */
    @Test
    void orderTwoZeroOneOfMatrixA() {
        assertEquals(13.0 / 18.0, new APLC(matrixA()).applyAsDouble(order(2, 0, 1)), DELTA);
    }

    /**
     * Order [1,2,0]: t1 = 1, t2 = 2, t0 = 3.
     * l0: t1 -> 1. l1: t1 -> 1. l2: t2 -> 2. sum = 4; APLC = 13/18.
     */
    @Test
    void orderOneTwoZeroOfMatrixA() {
        assertEquals(13.0 / 18.0, new APLC(matrixA()).applyAsDouble(order(1, 2, 0)), DELTA);
    }

    @Test
    void differentOrdersGiveDifferentValues() {
        final APLC aplc = new APLC(matrixA());
        assertNotEquals(aplc.applyAsDouble(order(0, 1, 2)), aplc.applyAsDouble(order(2, 1, 0)), DELTA);
        assertNotEquals(aplc.applyAsDouble(order(1, 0, 2)), aplc.applyAsDouble(order(1, 2, 0)), DELTA);
    }

    @Test
    void bestOrderIsBetterThanWorstOrder() {
        final APLC aplc = new APLC(matrixA());
        final double worst = aplc.applyAsDouble(order(0, 1, 2)); // sum 6, the largest possible sum
        final double best = aplc.applyAsDouble(order(2, 1, 0));  // sum 4, the smallest possible sum
        assertTrue(best > worst);
        assertEquals(0.5, worst, DELTA);
        assertEquals(13.0 / 18.0, best, DELTA);
    }

    /**
     * Swapping the first two tests changes the value ([0,2,1] gives sum 5, [2,0,1] gives sum 4).
     * (In a permutation, two orders cannot differ in exactly one position.)
     */
    @Test
    void swappingTheFirstTwoTestsChangesTheValue() {
        final APLC aplc = new APLC(matrixA());
        assertEquals(11.0 / 18.0, aplc.applyAsDouble(order(0, 2, 1)), DELTA);
        assertEquals(13.0 / 18.0, aplc.applyAsDouble(order(2, 0, 1)), DELTA);
    }

    // ---------- non-square matrix B (n = 2, m = 3) ----------

    /**
     * Order [0,1]: t0 covers all three lines at position 1 -> TL = 1 for every line; sum = 3.
     * APLC = 1 - 3/(2*3) + 1/(2*2) = 1 - 0.5 + 0.25 = 0.75.
     */
    @Test
    void fullCoverageTestFirstOnNonSquareMatrix() {
        assertEquals(0.75, new APLC(matrixB()).applyAsDouble(order(0, 1)), DELTA);
    }

    /**
     * Order [1,0]: l0: t1 (position 1) -> 1. l1: t0 (position 2) -> 2. l2: t0 -> 2. sum = 5.
     * APLC = 1 - 5/6 + 1/4 = 5/12.
     */
    @Test
    void fullCoverageTestLastOnNonSquareMatrix() {
        assertEquals(5.0 / 12.0, new APLC(matrixB()).applyAsDouble(order(1, 0)), DELTA);
    }

    // ---------- maximise / minimise ----------

    @Test
    void maximiseIsTheAplcAndMinimiseIsOneMinusAplc() {
        final APLC aplc = new APLC(matrixA());
        final TestOrder best = order(2, 1, 0);
        final TestOrder worst = order(0, 1, 2);

        assertEquals(13.0 / 18.0, aplc.maximise(best), DELTA);
        assertEquals(5.0 / 18.0, aplc.minimise(best), DELTA);
        assertEquals(0.5, aplc.maximise(worst), DELTA);
        assertEquals(0.5, aplc.minimise(worst), DELTA);
        assertEquals(aplc.applyAsDouble(best), aplc.maximise(best), 0.0);
    }

    @Test
    void maximisePlusMinimiseIsOne() {
        final APLC aplc = new APLC(matrixA());
        final int[][] orders = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
        for (final int[] positions : orders) {
            final TestOrder order = order(positions);
            assertEquals(1.0, aplc.maximise(order) + aplc.minimise(order), DELTA);
        }
    }

    @Test
    void minimiseIsLowerForBetterOrders() {
        final APLC aplc = new APLC(matrixA());
        assertTrue(aplc.minimise(order(2, 1, 0)) < aplc.minimise(order(0, 1, 2)));
    }

    // ---------- uncovered lines ----------

    /**
     * Matrix A has the all-false column l3. Without it (3 x 3) every order gets the same value,
     * since uncovered lines are ignored (m counts only covered lines).
     */
    @Test
    void allFalseColumnIsIgnored() {
        final boolean[][] withoutUncovered = {
                {true, false, false},
                {true, true, false},
                {false, true, true}
        };
        final APLC with = new APLC(matrixA());
        final APLC without = new APLC(withoutUncovered);
        final int[][] orders = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
        for (final int[] positions : orders) {
            assertEquals(without.applyAsDouble(order(positions)), with.applyAsDouble(order(positions)), DELTA);
        }
    }

    @Test
    void allFalseColumnsInTheMiddleAreIgnored() {
        final boolean[][] padded = {
                {true, false, false, false, false},
                {true, false, true, false, false},
                {false, false, true, true, false}
        };
        // same coverage as matrix A with all-false columns inserted
        final APLC aplc = new APLC(padded);
        assertEquals(0.5, aplc.applyAsDouble(order(0, 1, 2)), DELTA);
        assertEquals(13.0 / 18.0, aplc.applyAsDouble(order(2, 1, 0)), DELTA);
    }

    // ---------- m = 0 ----------

    @Test
    void allFalseMatrixGivesZeroFitnessAndOneEnergy() {
        final APLC aplc = new APLC(new boolean[][]{{false, false, false}, {false, false, false}});
        final TestOrder order = order(1, 0);
        assertEquals(0.0, aplc.applyAsDouble(order), 0.0);
        assertEquals(0.0, aplc.maximise(order), 0.0);
        assertEquals(1.0, aplc.minimise(order), 0.0);
    }

    @Test
    void emptyMatrixGivesZeroFitnessAndOneEnergy() {
        final APLC aplc = new APLC(new boolean[0][]);
        final TestOrder empty = order();
        assertEquals(0.0, aplc.applyAsDouble(empty), 0.0);
        assertEquals(0.0, aplc.maximise(empty), 0.0);
        assertEquals(1.0, aplc.minimise(empty), 0.0);
    }

    @Test
    void emptyMatrixRejectsNonEmptyOrder() {
        final APLC aplc = new APLC(new boolean[0][]);
        final TestOrder single = order(0);
        assertThrows(IllegalArgumentException.class, () -> aplc.applyAsDouble(single));
    }

    @Test
    void matrixWithoutColumnsGivesZeroFitnessAndOneEnergy() {
        final APLC aplc = new APLC(new boolean[2][0]);
        final TestOrder order = order(1, 0);
        assertEquals(0.0, aplc.applyAsDouble(order), 0.0);
        assertEquals(0.0, aplc.maximise(order), 0.0);
        assertEquals(1.0, aplc.minimise(order), 0.0);
    }

    // ---------- single test, all covering ----------

    /**
     * n = 1, m = 1: TL = 1; APLC = 1 - 1/1 + 1/2 = 0.5.
     */
    @Test
    void singleTestCoveringOneLine() {
        assertEquals(0.5, new APLC(new boolean[][]{{true}}).applyAsDouble(order(0)), DELTA);
    }

    /**
     * n = 1, lines l0 and l2 covered (m = 2): TL = 1 each; sum = 2; APLC = 1 - 2/2 + 1/2 = 0.5.
     */
    @Test
    void singleTestIgnoresUncoveredLine() {
        assertEquals(0.5, new APLC(new boolean[][]{{true, false, true}}).applyAsDouble(order(0)), DELTA);
    }

    @Test
    void singleTestCoveringNothing() {
        assertEquals(0.0, new APLC(new boolean[][]{{false}}).applyAsDouble(order(0)), 0.0);
    }

    /**
     * 2 tests x 2 lines, all true: every line has TL = 1, sum = 2; APLC = 1 - 2/4 + 1/4 = 0.75
     * for both orders.
     */
    @Test
    void fullyCoveringTestsGiveTheSameValueForEveryOrder() {
        final APLC aplc = new APLC(new boolean[][]{{true, true}, {true, true}});
        assertEquals(0.75, aplc.applyAsDouble(order(0, 1)), DELTA);
        assertEquals(0.75, aplc.applyAsDouble(order(1, 0)), DELTA);
    }

    // ---------- argument checks ----------

    @Test
    void nullMatrixThrowsNullPointerException() {
        assertThrows(NullPointerException.class, () -> new APLC(null));
    }

    @Test
    void nullRowThrowsNullPointerException() {
        assertThrows(NullPointerException.class, () -> new APLC(new boolean[][]{null}));
        assertThrows(NullPointerException.class, () -> new APLC(new boolean[][]{{true}, null}));
        assertThrows(NullPointerException.class, () -> new APLC(new boolean[][]{null, {true}}));
    }

    @Test
    void raggedMatrixThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class,
                () -> new APLC(new boolean[][]{{true, false}, {true}}));
        assertThrows(IllegalArgumentException.class,
                () -> new APLC(new boolean[][]{{true}, {true, false}}));
        assertThrows(IllegalArgumentException.class,
                () -> new APLC(new boolean[][]{{true}, {true}, {true, false}}));
    }

    @Test
    void nullOrderThrowsNullPointerException() {
        final APLC aplc = new APLC(matrixA());
        assertThrows(NullPointerException.class, () -> aplc.applyAsDouble(null));
        assertThrows(NullPointerException.class, () -> aplc.maximise(null));
        assertThrows(NullPointerException.class, () -> aplc.minimise(null));
    }

    @Test
    void orderWithWrongSizeThrowsIllegalArgumentException() {
        final APLC aplc = new APLC(matrixA());
        final TestOrder tooShort = order(1, 0);
        final TestOrder tooLong = order(0, 1, 2, 3);
        assertThrows(IllegalArgumentException.class, () -> aplc.applyAsDouble(tooShort));
        assertThrows(IllegalArgumentException.class, () -> aplc.applyAsDouble(tooLong));
        assertThrows(IllegalArgumentException.class, () -> aplc.maximise(tooShort));
        assertThrows(IllegalArgumentException.class, () -> aplc.minimise(tooLong));
    }

    @Test
    void orderWithWrongSizeIsRejectedEvenIfNoLineIsCovered() {
        final APLC aplc = new APLC(new boolean[][]{{false}, {false}});
        final TestOrder wrong = order(0);
        assertThrows(IllegalArgumentException.class, () -> aplc.applyAsDouble(wrong));
    }

    // ---------- defensive copy, no side effects ----------

    @Test
    void modifyingTheMatrixAfterConstructionDoesNotChangeTheResult() {
        final boolean[][] matrix = matrixA();
        final APLC aplc = new APLC(matrix);
        final double before = aplc.applyAsDouble(order(0, 1, 2));

        for (final boolean[] row : matrix) {
            java.util.Arrays.fill(row, false);
        }

        assertEquals(0.5, before, DELTA);
        assertEquals(before, aplc.applyAsDouble(order(0, 1, 2)), 0.0);
        assertEquals(13.0 / 18.0, aplc.applyAsDouble(order(2, 1, 0)), DELTA);
    }

    @Test
    void modifyingASingleCellAfterConstructionDoesNotChangeTheResult() {
        final boolean[][] matrix = matrixA();
        final APLC aplc = new APLC(matrix);
        matrix[2][2] = false;
        matrix[0][0] = false;
        assertEquals(0.5, aplc.applyAsDouble(order(0, 1, 2)), DELTA);
    }

    @Test
    void evaluationDoesNotModifyTheOrder() {
        final APLC aplc = new APLC(matrixA());
        final TestOrder order = order(2, 0, 1);
        aplc.applyAsDouble(order);
        aplc.maximise(order);
        aplc.minimise(order);
        assertArrayEquals(new int[]{2, 0, 1}, order.getPositions());
    }

    @Test
    void repeatedEvaluationsGiveTheSameValue() {
        final APLC aplc = new APLC(matrixA());
        final TestOrder order = order(1, 2, 0);
        final double first = aplc.applyAsDouble(order);
        assertEquals(first, aplc.applyAsDouble(order), 0.0);
        assertEquals(first, aplc.applyAsDouble(order), 0.0);
    }

    // ---------- Lift matrix ----------

    @Test
    void liftMatrixGivesDifferentValuesInUnitIntervalForIdentityAndReversedOrder() throws IOException {
        final boolean[][] matrix = Utils.parseCoverageMatrix(new File("coverage_matrices/Lift.txt"));
        final int n = matrix.length;
        final int[] identity = new int[n];
        final int[] reversed = new int[n];
        for (int i = 0; i < n; i++) {
            identity[i] = i;
            reversed[i] = n - 1 - i;
        }
        final APLC aplc = new APLC(matrix);

        final double forIdentity = aplc.applyAsDouble(order(identity));
        final double forReversed = aplc.applyAsDouble(order(reversed));

        assertTrue(forIdentity >= 0.0 && forIdentity <= 1.0);
        assertTrue(forReversed >= 0.0 && forReversed <= 1.0);
        assertNotEquals(forIdentity, forReversed, DELTA);
        assertEquals(forIdentity, aplc.applyAsDouble(order(identity)), 0.0);
        assertEquals(1.0, aplc.maximise(order(reversed)) + aplc.minimise(order(reversed)), DELTA);
    }

    // ---------- comparison with a naive reference implementation ----------

    /**
     * Straightforward reference: for every line scan the order until a covering test is found.
     */
    private static double naiveAplc(final boolean[][] matrix, final int[] order) {
        final int n = order.length;
        final int lines = matrix.length == 0 ? 0 : matrix[0].length;
        long sum = 0;
        int covered = 0;
        for (int line = 0; line < lines; line++) {
            for (int position = 0; position < n; position++) {
                if (matrix[order[position]][line]) {
                    sum += position + 1;
                    covered++;
                    break;
                }
            }
        }
        if (covered == 0) {
            return 0.0;
        }
        return 1.0 - (double) sum / ((double) n * covered) + 1.0 / (2.0 * n);
    }

    @Test
    void matchesNaiveReferenceOnRandomMatricesAndStaysInUnitInterval() {
        Randomness.random().setSeed(31337);
        for (int trial = 0; trial < 300; trial++) {
            final int n = 1 + Randomness.random().nextInt(10);
            final int lines = Randomness.random().nextInt(12);
            final boolean[][] matrix = new boolean[n][lines];
            for (int test = 0; test < n; test++) {
                for (int line = 0; line < lines; line++) {
                    matrix[test][line] = Randomness.random().nextInt(3) == 0;
                }
            }
            final APLC aplc = new APLC(matrix);
            final TestOrder order = new TestOrderGenerator(Randomness.random(), mutation(), n).get();

            final double value = aplc.applyAsDouble(order);

            assertEquals(naiveAplc(matrix, order.getPositions()), value, DELTA);
            assertTrue(value >= 0.0 && value <= 1.0, "value out of range: " + value);
            assertEquals(1.0, aplc.maximise(order) + aplc.minimise(order), DELTA);
        }
    }
}
