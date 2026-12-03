package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.APLC;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.AlgorithmBuilder;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Utils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Compares the search algorithms (built exactly like the command line application builds them) on the Lift coverage
 * matrix: 30 seeded runs with a budget of 1000 fitness evaluations each.
 */
// LLM-generated, see LLM/10_genetic_algorithm.md
class AlgorithmQualityTest {

    private static final int RUNS = 30;
    private static final int BUDGET = 1000;
    private static final long SEED = 2024;

    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    private static boolean[][] liftMatrix() throws IOException {
        return Utils.parseCoverageMatrix(new File("coverage_matrices/Lift.txt"));
    }

    private static double meanAplc(final SearchAlgorithmType type, final boolean[][] matrix) {
        Randomness.random().setSeed(SEED);
        final SearchAlgorithm<TestOrder> algorithm = AlgorithmBuilder.build(type, BUDGET, matrix, Randomness.random());
        final APLC aplc = new APLC(matrix);
        double sum = 0.0;
        for (int run = 0; run < RUNS; run++) {
            final TestOrder solution = algorithm.findSolution();
            assertEquals(matrix.length, solution.size());
            assertTrue(TestOrder.isValid(solution.getPositions()));
            sum += aplc.applyAsDouble(solution);
        }
        return sum / RUNS;
    }

    @Test
    void simulatedAnnealingIsNotWorseThanRandomSearchOnLift() throws IOException {
        final boolean[][] matrix = liftMatrix();
        final double randomSearch = meanAplc(SearchAlgorithmType.RANDOM_SEARCH, matrix);
        final double annealing = meanAplc(SearchAlgorithmType.SIMULATED_ANNEALING, matrix);
        assertTrue(annealing >= randomSearch, "SA mean " + annealing + " < RS mean " + randomSearch);
    }

    @Test
    void geneticAlgorithmIsNotWorseThanRandomSearchOnLift() throws IOException {
        final boolean[][] matrix = liftMatrix();
        final double randomSearch = meanAplc(SearchAlgorithmType.RANDOM_SEARCH, matrix);
        final double genetic = meanAplc(SearchAlgorithmType.SIMPLE_GENETIC_ALGORITHM, matrix);
        assertTrue(genetic >= randomSearch, "GA mean " + genetic + " < RS mean " + randomSearch);
    }

    @Test
    void everyAlgorithmReturnsValidOrdersWithValuesInTheUnitInterval() throws IOException {
        final boolean[][] matrix = liftMatrix();
        for (final SearchAlgorithmType type : SearchAlgorithmType.values()) {
            final double mean = meanAplc(type, matrix);
            assertTrue(mean > 0.0 && mean <= 1.0, type + " mean " + mean);
        }
    }
}
