package de.uni_passau.fim.se2.se.test_prioritisation.encodings;

import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;

import java.util.Objects;
import java.util.Random;

/**
 * A generator for random test case orderings of a regression test suite. In the literature, indices
 * would start at 1. However, we let them start at 0 as this simplifies the implementation. The
 * highest index is given by the number of test cases minus 1. The range of indices is contiguous.
 */
public class TestOrderGenerator implements EncodingGenerator<TestOrder> {

    /**
     * The source of randomness.
     */
    private final Random random;

    /**
     * The mutation that every generated ordering uses.
     */
    private final Mutation<TestOrder> mutation;

    /**
     * The number of test cases in every generated ordering.
     */
    private final int testCases;

    /**
     * Creates a new test order generator with the given mutation and number of test cases.
     *
     * @param random     the source of randomness
     * @param mutation   the elementary transformation that the generated orderings will use
     * @param testCases  the number of test cases in the ordering; zero is allowed and yields empty orderings
     * @throws NullPointerException     if {@code random} or {@code mutation} is {@code null}
     * @throws IllegalArgumentException if {@code testCases} is negative
     */
    // LLM-generated, see LLM/02_generator_and_dof.md
    public TestOrderGenerator(final Random random, final Mutation<TestOrder> mutation, final int testCases) {
        this.random = Objects.requireNonNull(random, "random must not be null");
        this.mutation = Objects.requireNonNull(mutation, "mutation must not be null");
        if (testCases < 0) {
            throw new IllegalArgumentException("The number of test cases must not be negative: " + testCases);
        }
        this.testCases = testCases;
    }

    /**
     * Creates and returns a random permutation of test cases. The permutation of the numbers
     * {@code 0..testCases-1} is drawn with the Fisher-Yates shuffle using only the injected source of randomness.
     * Every call returns a new {@link TestOrder} with its own backing array. For zero or one test case no
     * randomness is consumed.
     *
     * @return random test case ordering
     */
    // LLM-generated, see LLM/02_generator_and_dof.md
    @Override
    public TestOrder get() {
        final int[] positions = new int[testCases];
        for (int i = 0; i < testCases; i++) {
            positions[i] = i;
        }
        for (int i = testCases - 1; i > 0; i--) {
            final int j = random.nextInt(i + 1);
            final int tmp = positions[i];
            positions[i] = positions[j];
            positions[j] = tmp;
        }
        return new TestOrder(mutation, positions);
    }
}
