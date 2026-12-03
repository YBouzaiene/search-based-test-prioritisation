package de.uni_passau.fim.se2.se.test_prioritisation.mutations;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;

import java.util.Objects;
import java.util.Random;

/**
 * A mutation that shifts a test to the beginning of the sequence.
 */
public class ShiftToBeginningMutation implements Mutation<TestOrder> {

    /**
     * The internal source of randomness.
     */
    private final Random random;

    public ShiftToBeginningMutation(final Random random) {
        this.random = random;
    }

    /**
     * Shifts a test to the beginning of the sequence.
     * <p>
     * For a test order of size {@code n >= 2}, an index {@code idx} in the range {@code [1, n-1]} is chosen
     * uniformly at random (index 0 is excluded as moving it would not change anything) via
     * {@code 1 + random.nextInt(n - 1)}. The element at {@code idx} is moved to the front and the elements
     * at the positions {@code 0..idx-1} are shifted one position to the right. For example, {@code [2,4,1,0,3]}
     * with {@code idx = 2} becomes {@code [1,2,4,0,3]}.
     * <p>
     * The given test order is never modified; a new {@link TestOrder} is returned that uses the same mutation
     * instance as the given one. For {@code n <= 1} nothing can be shifted, so an equal copy is returned and
     * the source of randomness is not used.
     *
     * @param encoding the test order to be mutated
     * @return the mutated test order (a new object)
     * @throws NullPointerException if {@code encoding} is {@code null}
     */
    // LLM-generated, see LLM/03_shift_mutation.md
    @Override
    public TestOrder apply(TestOrder encoding) {
        Objects.requireNonNull(encoding, "encoding must not be null");
        final int[] source = encoding.getPositions();
        final int[] result = source.clone();
        if (source.length >= 2) {
            final int index = 1 + random.nextInt(source.length - 1);
            final int moved = source[index];
            // shift the elements 0..index-1 one position to the right and put the chosen one in front
            System.arraycopy(source, 0, result, 1, index);
            result[0] = moved;
        }
        return new TestOrder(encoding.getMutation(), result);
    }
}
