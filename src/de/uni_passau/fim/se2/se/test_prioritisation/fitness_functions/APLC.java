package de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Utils;

import java.util.Arrays;
import java.util.Objects;


/**
 * The Average Percentage of Lines Covered (APLC) fitness function.
 * <p>
 * For a test order with {@code n} tests and a coverage matrix in which {@code m} lines are covered by at least
 * one test, the APLC is defined as
 * <pre>
 *     APLC = 1 - (TL_1 + ... + TL_m) / (n * m) + 1 / (2n)
 * </pre>
 * where {@code TL_i} is the 1-based position (in the given order) of the first test that covers the i-th
 * covered line. Lines that are not covered by any test are ignored. Higher values are better.
 */
public final class APLC implements FitnessFunction<TestOrder> {

    /**
     * The coverage matrix to be used when computing the APLC metric. This is a private deep copy.
     * Rows are tests and columns are lines.
     */
    private final boolean[][] coverageMatrix;

    /**
     * The number of tests, i.e. the number of rows of the coverage matrix.
     */
    private final int tests;

    /**
     * For every line that is covered by at least one test, the indices of the tests that cover it.
     * Lines that are not covered by any test do not occur here.
     */
    private final int[][] coveringTests;

    /**
     * Creates a new APLC fitness function with the given coverage matrix.
     * The matrix is copied, so later modifications of the argument do not affect this fitness function.
     * Rows correspond to tests and columns to lines of code; the matrix must be rectangular.
     * An empty matrix (no tests) or a matrix without columns (no lines) is allowed; for such a matrix
     * (and for a matrix in which no line is covered at all) the APLC of every order is defined as {@code 0.0}.
     *
     * @param coverageMatrix the coverage matrix to be used when computing the APLC metric
     * @throws NullPointerException     if the matrix or one of its rows is {@code null}
     * @throws IllegalArgumentException if the matrix is not rectangular
     */
    // LLM-generated, see LLM/05_aplc.md
    public APLC(final boolean[][] coverageMatrix) {
        Objects.requireNonNull(coverageMatrix, "coverageMatrix must not be null");
        for (final boolean[] row : coverageMatrix) {
            Objects.requireNonNull(row, "coverageMatrix must not contain null rows");
        }
        if (!Utils.isRectangularMatrix(coverageMatrix)) {
            throw new IllegalArgumentException("The coverage matrix must be rectangular.");
        }

        this.tests = coverageMatrix.length;
        this.coverageMatrix = new boolean[tests][];
        for (int test = 0; test < tests; test++) {
            this.coverageMatrix[test] = coverageMatrix[test].clone();
        }

        final int lines = tests == 0 ? 0 : this.coverageMatrix[0].length;
        final int[][] covering = new int[lines][];
        int coveredLines = 0;
        for (int line = 0; line < lines; line++) {
            int count = 0;
            for (int test = 0; test < tests; test++) {
                if (this.coverageMatrix[test][line]) {
                    count++;
                }
            }
            if (count > 0) {
                final int[] coveringLine = new int[count];
                int next = 0;
                for (int test = 0; test < tests; test++) {
                    if (this.coverageMatrix[test][line]) {
                        coveringLine[next++] = test;
                    }
                }
                covering[coveredLines++] = coveringLine;
            }
        }
        this.coveringTests = Arrays.copyOf(covering, coveredLines);
    }


    /**
     * Computes and returns the APLC for the given order of test cases.
     * Orderings that achieve a higher rate of coverage are rewarded with higher values.
     * The APLC ranges between 0.0 and 1.0.
     * <p>
     * Only lines that are covered by at least one test are taken into account. If there is no such line
     * (all-false matrix, no tests or no lines), the APLC is defined as {@code 0.0} for every order.
     *
     * @param testOrder the proposed test order for which the fitness value will be computed
     * @return the APLC value of the given test order
     * @throws NullPointerException     if {@code null} is given
     * @throws IllegalArgumentException if the size of the test order differs from the number of tests
     *                                  (rows) of the coverage matrix
     */
    // LLM-generated, see LLM/05_aplc.md
    @Override
    public double applyAsDouble(final TestOrder testOrder) throws NullPointerException {
        Objects.requireNonNull(testOrder, "testOrder must not be null");
        if (testOrder.size() != tests) {
            throw new IllegalArgumentException("The test order has " + testOrder.size()
                    + " tests but the coverage matrix has " + tests + " rows.");
        }
        final int coveredLines = coveringTests.length;
        if (coveredLines == 0) {
            return 0.0;
        }

        // position[t] is the 0-based position of test t in the given order
        final int[] order = testOrder.getPositions();
        final int[] position = new int[tests];
        for (int index = 0; index < tests; index++) {
            position[order[index]] = index;
        }

        long sumOfFirstPositions = 0;
        for (final int[] covering : coveringTests) {
            int first = Integer.MAX_VALUE;
            for (final int test : covering) {
                if (position[test] < first) {
                    first = position[test];
                }
            }
            sumOfFirstPositions += first + 1L; // TL_i is 1-based
        }

        final double n = tests;
        return 1.0 - sumOfFirstPositions / (n * coveredLines) + 1.0 / (2.0 * n);
    }

    /**
     * Fitness for maximisation algorithms: the APLC itself, see {@link #applyAsDouble(TestOrder)}.
     * Higher is better; the value is in [0,1]. For a matrix without covered lines the value is {@code 0.0}.
     *
     * @param encoding the test order to calculate the fitness for
     * @return the APLC of the given test order
     * @throws NullPointerException     if {@code null} is given
     * @throws IllegalArgumentException if the size of the test order differs from the number of tests
     */
    // LLM-generated, see LLM/05_aplc.md
    @Override
    public double maximise(TestOrder encoding) throws NullPointerException {
        return applyAsDouble(encoding);
    }

    /**
     * Fitness for minimisation algorithms (energy): {@code 1 - APLC}, so that lower is better; the value
     * is in [0,1]. For a matrix without covered lines the value is {@code 1.0}.
     *
     * @param encoding the test order to calculate the energy for
     * @return {@code 1 - APLC} of the given test order
     * @throws NullPointerException     if {@code null} is given
     * @throws IllegalArgumentException if the size of the test order differs from the number of tests
     */
    // LLM-generated, see LLM/05_aplc.md
    @Override
    public double minimise(TestOrder encoding) throws NullPointerException {
        return 1.0 - applyAsDouble(encoding);
    }
}
