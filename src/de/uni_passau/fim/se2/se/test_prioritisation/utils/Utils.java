package de.uni_passau.fim.se2.se.test_prioritisation.utils;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

public class Utils {

    /**
     * Tells whether the coverage matrix is rectangular.
     *
     * @return {@code true} if rectangular, {@code false} otherwise
     */
    public static boolean isRectangularMatrix(boolean[][] coverageMatrix) {
        boolean rectangular = true;
        for (int i = 0; rectangular && i < coverageMatrix.length - 1; ) {
            // All rows in the matrix must have the same length.
            rectangular = coverageMatrix[i++].length == coverageMatrix[i].length;
        }
        return rectangular;
    }

    /**
     * Returns the order of the test cases as a string.
     *
     * @param testCases the test cases to order
     * @param solution  the solution to use
     * @return the order of the test cases as a string
     */
    public static String getTestCaseOrder(final String[] testCases, final TestOrder solution) {
        final int[] ordering = solution.getPositions().clone();
        assert testCases.length == ordering.length;
        final String[] testCaseOrder = new String[testCases.length];
        for (int i = 0; i < ordering.length; i++) {
            testCaseOrder[i] = testCases[ordering[i]];
        }
        return Arrays.toString(testCaseOrder);
    }

    /**
     * Returns the number of degrees of freedom of the test case prioritization problem with regard
     * to the given number of test cases that need to be prioritized.
     *
     * The test case prioritization problem is a permutation of {@code n} tests, which has {@code n - 1}
     * degrees of freedom. For {@code n <= 0} (no tests) there is nothing to choose, so {@code 0} is returned;
     * this method never throws and never overflows.
     *
     * @param testCases the number of test cases to prioritize
     * @return degrees of freedom, i.e. {@code testCases - 1}, or {@code 0} if {@code testCases <= 0}
     */
    // LLM-generated, see LLM/02_generator_and_dof.md
    public static int degreesOfFreedom(final int testCases) {
        return testCases <= 0 ? 0 : testCases - 1;
    }

    /**
     * Parses a coverage matrix from a string.
     *
     * @param matrixFile the string representation of the coverage matrix
     * @return the parsed coverage matrix
     * @throws IOException if the supplied file could not be read
     */
    public static boolean[][] parseCoverageMatrix(File matrixFile) throws IOException {
        List<String> matrix = Files.readAllLines(matrixFile.toPath());

        // Remove outer brackets
        matrix.removeFirst();
        matrix.removeLast();

        // Initialize 2D boolean array
        boolean[][] parsedMatrix = new boolean[matrix.size()][];

        for (int i = 0; i < matrix.size(); i++) {
            // Remove any remaining brackets and split by comma
            String[] values = matrix.get(i).replace("[", "").replace("]", "").split(", ");
            parsedMatrix[i] = new boolean[values.length];
            for (int j = 0; j < values.length; j++) {
                // Parse "true" or "false" as boolean
                parsedMatrix[i][j] = Boolean.parseBoolean(values[j]);
            }
        }

        return parsedMatrix;
    }
}
