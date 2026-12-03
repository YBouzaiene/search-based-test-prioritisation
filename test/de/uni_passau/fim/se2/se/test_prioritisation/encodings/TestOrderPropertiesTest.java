package de.uni_passau.fim.se2.se.test_prioritisation.encodings;

import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import net.jqwik.api.Arbitraries;
import net.jqwik.api.Arbitrary;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.Provide;

import java.util.Arrays;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

// LLM-generated, see LLM/01_test_order.md
class TestOrderPropertiesTest {

    /**
     * Generates permutations of 0..n-1 (0 <= n <= 60): a list of random sort keys is generated and the
     * indices are sorted by their key. The sort is a permutation of the indices by construction.
     */
    @Provide
    Arbitrary<int[]> permutations() {
        return Arbitraries.integers().list().ofMaxSize(60).map(keys -> {
            final Integer[] indices = IntStream.range(0, keys.size()).boxed().toArray(Integer[]::new);
            Arrays.sort(indices, (a, b) -> Integer.compare(keys.get(a), keys.get(b)));
            return Arrays.stream(indices).mapToInt(Integer::intValue).toArray();
        });
    }

    @SuppressWarnings("unchecked")
    private static Mutation<TestOrder> mutation() {
        return mock(Mutation.class);
    }

    @Property(tries = 200)
    void everyPermutationIsValid(@ForAll("permutations") int[] permutation) {
        assertTrue(TestOrder.isValid(permutation));
    }

    @Property(tries = 200)
    void replacingAnEntryByADuplicateIsInvalid(@ForAll("permutations") int[] permutation) {
        if (permutation.length < 2) {
            return;
        }
        final int[] broken = permutation.clone();
        broken[0] = broken[1];
        assertFalse(TestOrder.isValid(broken));
    }

    @Property(tries = 200)
    void deepCopyEqualsOriginalContents(@ForAll("permutations") int[] permutation) {
        final TestOrder order = new TestOrder(mutation(), permutation);
        final TestOrder copy = order.deepCopy();
        assertArrayEquals(permutation, copy.getPositions());
        assertNotSame(order.getPositions(), copy.getPositions());
    }
}
