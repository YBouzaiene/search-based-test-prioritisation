package de.uni_passau.fim.se2.se.test_prioritisation.encodings;

import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;

import java.util.Arrays;
import java.util.Objects;


public class TestOrder extends Encoding<TestOrder> {

    /**
     * Internal backing array that stores the actual ordering of the tests. By convention, we assign
     * a unique number to every test case. The number range starts at 0, ends at n-1 and is
     * contiguous. The position of a test case in the regression test suite corresponds to the
     * position of its unique number in this array. A valid test case prioritization must not
     * contain numbers outside this range. Also, the same number must not occur twice. These
     * requirements can be checked with {@code isValid(final int[] tests)}.
     */
    private final int[] positions;

    /**
     * Creates a new test order with the given mutation and test case ordering.
     * The given array is copied, so later modifications of the argument do not affect this test order.
     *
     * @param mutation  the mutation to be used with this encoding
     * @param positions the test case ordering
     * @throws NullPointerException     if {@code mutation} or {@code positions} is {@code null}
     * @throws IllegalArgumentException if {@code positions} is not a valid test order
     *                                  (see {@link #isValid(int[])}); the empty array is valid
     */
    // LLM-generated, see LLM/01_test_order.md
    public TestOrder(Mutation<TestOrder> mutation, int[] positions) {
        super(mutation);
        Objects.requireNonNull(positions, "positions must not be null");
        if (!isValid(positions)) {
            throw new IllegalArgumentException("Not a valid test order: " + Arrays.toString(positions));
        }
        this.positions = positions.clone();
    }

    /**
     * Tells whether the given array represents a valid regression test case prioritization encoding.
     * By convention, we require that every test must have a unique identifier starting at 0.
     * Since ranges are contiguous, this implies that numbers must only occur once and be located in the range from 0 to n -1.
     * <p>
     * Edge cases: the empty array is valid (a permutation of zero tests); {@code null} is not valid
     * and yields {@code false} instead of throwing an exception.
     *
     * @param tests the test suite prioritization array to check
     * @return {@code true} if the given prioritization is valid, {@code false} otherwise
     */
    // LLM-generated, see LLM/01_test_order.md
    public static boolean isValid(final int[] tests) {
        if (tests == null) {
            return false;
        }
        final boolean[] seen = new boolean[tests.length];
        for (final int test : tests) {
            if (test < 0 || test >= tests.length || seen[test]) {
                return false;
            }
            seen[test] = true;
        }
        return true;
    }

    /**
     * {@inheritDoc}
     * <p>
     * The copy has its own backing array but shares the (stateless) mutation instance of this test order.
     */
    // LLM-generated, see LLM/01_test_order.md
    @Override
    public TestOrder deepCopy() {
        return new TestOrder(getMutation(), positions);
    }

    /**
     * Returns the number of test cases in this test case ordering.
     *
     * @return the number of test cases
     */
    public int size() {
        return positions.length;
    }

    /**
     * Returns a reference to the underlying internal backing array.
     *
     * @return the orderings array
     */
    public int[] getPositions() {
        return positions;
    }


    @Override
    public TestOrder self() {
        return this;
    }

}
