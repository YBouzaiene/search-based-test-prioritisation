package de.uni_passau.fim.se2.se.test_prioritisation.mutations;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// LLM-generated, see LLM/03_shift_mutation.md
class ShiftToBeginningMutationTest {

    @SuppressWarnings("unchecked")
    private static Mutation<TestOrder> mutation() {
        return mock(Mutation.class);
    }

    private static TestOrder order(final int... positions) {
        return new TestOrder(mutation(), positions);
    }

    /**
     * The global source of randomness cannot be restored exactly, so it is re-seeded with a fresh value
     * after every test to not leak a fixed seed into other tests.
     */
    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    // ---------- exact results with a mocked Random ----------

    /**
     * Assignment example. n = 5, nextInt(4) = 1 -> idx = 1 + 1 = 2.
     * source [2,4,1,0,3]: moved = source[2] = 1; arraycopy(source[0..1] = [2,4]) to result[1..2];
     * result[0] = 1 -> [1,2,4,0,3].
     */
    @Test
    void assignmentExampleMovesElementAtIndexTwoToTheFront() {
        final Random random = mock(Random.class);
        when(random.nextInt(4)).thenReturn(1);

        final TestOrder result = new ShiftToBeginningMutation(random).apply(order(2, 4, 1, 0, 3));

        assertArrayEquals(new int[]{1, 2, 4, 0, 3}, result.getPositions());
        verify(random).nextInt(4);
        verifyNoMoreInteractions(random);
    }

    /**
     * Lower boundary idx = 1. n = 4, nextInt(3) = 0 -> idx = 1.
     * source [0,1,2,3]: moved = 1; result[1] = source[0] = 0; result[0] = 1 -> [1,0,2,3].
     */
    @Test
    void lowerBoundaryIndexOneSwapsTheFirstTwoElements() {
        final Random random = mock(Random.class);
        when(random.nextInt(3)).thenReturn(0);

        final TestOrder result = new ShiftToBeginningMutation(random).apply(order(0, 1, 2, 3));

        assertArrayEquals(new int[]{1, 0, 2, 3}, result.getPositions());
        verify(random).nextInt(3);
    }

    /**
     * Upper boundary idx = n-1. n = 4, nextInt(3) = 2 -> idx = 3.
     * source [2,0,3,1]: moved = source[3] = 1; arraycopy(source[0..2] = [2,0,3]) to result[1..3];
     * result[0] = 1 -> [1,2,0,3].
     */
    @Test
    void upperBoundaryIndexMovesTheLastElementToTheFront() {
        final Random random = mock(Random.class);
        when(random.nextInt(3)).thenReturn(2);

        final TestOrder result = new ShiftToBeginningMutation(random).apply(order(2, 0, 3, 1));

        assertArrayEquals(new int[]{1, 2, 0, 3}, result.getPositions());
        verify(random).nextInt(3);
    }

    /**
     * Middle index. n = 6, nextInt(5) = 3 -> idx = 4.
     * source [5,3,0,4,1,2]: moved = source[4] = 1; arraycopy(source[0..3] = [5,3,0,4]) to result[1..4];
     * result[5] stays 2 -> [1,5,3,0,4,2].
     */
    @Test
    void elementsBehindTheChosenIndexStayInPlace() {
        final Random random = mock(Random.class);
        when(random.nextInt(5)).thenReturn(3);

        final TestOrder result = new ShiftToBeginningMutation(random).apply(order(5, 3, 0, 4, 1, 2));

        assertArrayEquals(new int[]{1, 5, 3, 0, 4, 2}, result.getPositions());
    }

    /**
     * n = 2: nextInt(1) must be called (bound is n-1 = 1) and returns 0 -> idx = 1.
     * [0,1] -> moved = 1, result[1] = 0 -> [1,0]; [1,0] -> moved = 0, result[1] = 1 -> [0,1].
     */
    @Test
    void sizeTwoAlwaysSwaps() {
        final Random random = mock(Random.class);
        when(random.nextInt(1)).thenReturn(0);
        final ShiftToBeginningMutation mutation = new ShiftToBeginningMutation(random);

        assertArrayEquals(new int[]{1, 0}, mutation.apply(order(0, 1)).getPositions());
        assertArrayEquals(new int[]{0, 1}, mutation.apply(order(1, 0)).getPositions());
        verify(random, times(2)).nextInt(1);
        verifyNoMoreInteractions(random);
    }

    /**
     * Unstubbed mock returns 0 -> idx = 1 for every n. n = 5, [4,3,2,1,0] -> moved = 3,
     * result[1] = 4 -> [3,4,2,1,0].
     */
    @Test
    void indexIsAlwaysAtLeastOne() {
        final Random random = mock(Random.class);
        final TestOrder result = new ShiftToBeginningMutation(random).apply(order(4, 3, 2, 1, 0));
        assertArrayEquals(new int[]{3, 4, 2, 1, 0}, result.getPositions());
    }

    // ---------- n <= 1 ----------

    @Test
    void emptyOrderIsReturnedAsEqualCopyWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final TestOrder input = order();

        final TestOrder result = new ShiftToBeginningMutation(random).apply(input);

        assertNotSame(input, result);
        assertEquals(0, result.size());
        verifyNoInteractions(random);
    }

    @Test
    void singleElementOrderIsReturnedAsEqualCopyWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final TestOrder input = order(0);

        final TestOrder result = new ShiftToBeginningMutation(random).apply(input);

        assertNotSame(input, result);
        assertNotSame(input.getPositions(), result.getPositions());
        assertArrayEquals(new int[]{0}, result.getPositions());
        verifyNoInteractions(random);
    }

    // ---------- immutability, identity ----------

    @Test
    void inputIsNeverModified() {
        final Random random = mock(Random.class);
        when(random.nextInt(4)).thenReturn(2);
        final TestOrder input = order(3, 1, 4, 0, 2);
        final int[] backing = input.getPositions();

        final TestOrder result = new ShiftToBeginningMutation(random).apply(input);

        assertArrayEquals(new int[]{3, 1, 4, 0, 2}, input.getPositions());
        assertSame(backing, input.getPositions());
        assertNotSame(input, result);
        assertNotSame(backing, result.getPositions());
        // idx = 3, moved = 0 -> [0,3,1,4,2]
        assertArrayEquals(new int[]{0, 3, 1, 4, 2}, result.getPositions());
    }

    @Test
    void resultKeepsTheMutationInstanceOfTheInput() {
        final Random random = mock(Random.class);
        final Mutation<TestOrder> own = mutation();
        final TestOrder input = new TestOrder(own, new int[]{0, 1, 2});

        final TestOrder result = new ShiftToBeginningMutation(random).apply(input);

        assertSame(own, result.getMutation());
    }

    @Test
    void emptyAndSingletonResultsKeepTheMutationInstance() {
        final Random random = mock(Random.class);
        final ShiftToBeginningMutation mutation = new ShiftToBeginningMutation(random);
        final Mutation<TestOrder> own = mutation();

        assertSame(own, mutation.apply(new TestOrder(own, new int[0])).getMutation());
        assertSame(own, mutation.apply(new TestOrder(own, new int[]{0})).getMutation());
    }

    @Test
    void nullInputThrowsNullPointerExceptionWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final ShiftToBeginningMutation mutation = new ShiftToBeginningMutation(random);
        assertThrows(NullPointerException.class, () -> mutation.apply(null));
        verifyNoInteractions(random);
    }

    @Test
    void mutateOfEncodingDelegatesToTheMutation() {
        // Encoding.mutate() applies the mutation stored in the encoding.
        final Random random = mock(Random.class);
        when(random.nextInt(2)).thenReturn(1);
        final TestOrder input = new TestOrder(new ShiftToBeginningMutation(random), new int[]{0, 1, 2});

        // nextInt(2) = 1 -> idx = 2, moved = 2 -> [2,0,1]
        assertArrayEquals(new int[]{2, 0, 1}, input.mutate().getPositions());
        assertArrayEquals(new int[]{0, 1, 2}, input.getPositions());
    }

    // ---------- real randomness ----------

    /**
     * Checks for random orders that the result is valid, one element k >= 1 moved to the front,
     * the elements 0..k-1 moved one position to the right and the elements after k are unchanged.
     */
    @Test
    void seededLoopMovesExactlyOneElementToTheFront() {
        Randomness.random().setSeed(2024);
        for (int n = 2; n <= 30; n++) {
            final TestOrderGenerator generator = new TestOrderGenerator(Randomness.random(), mutation(), n);
            final ShiftToBeginningMutation mutation = new ShiftToBeginningMutation(Randomness.random());
            for (int repetition = 0; repetition < 50; repetition++) {
                final TestOrder input = generator.get();
                final int[] before = input.getPositions().clone();

                final int[] after = mutation.apply(input).getPositions();

                assertTrue(TestOrder.isValid(after));
                assertEquals(n, after.length);
                assertArrayEquals(before, input.getPositions());

                final int k = indexOf(before, after[0]);
                assertTrue(k >= 1, "the element at index 0 must never be chosen");
                for (int i = 0; i < k; i++) {
                    assertEquals(before[i], after[i + 1]);
                }
                for (int i = k + 1; i < n; i++) {
                    assertEquals(before[i], after[i]);
                }
            }
        }
    }

    @Test
    void everyIndexExceptZeroIsChosenForFiveTests() {
        Randomness.random().setSeed(77);
        final ShiftToBeginningMutation mutation = new ShiftToBeginningMutation(Randomness.random());
        final TestOrder input = order(0, 1, 2, 3, 4);
        final Set<Integer> chosen = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            chosen.add(mutation.apply(input).getPositions()[0]);
        }
        // the moved element equals its former index because the input is the identity
        assertEquals(Set.of(1, 2, 3, 4), chosen);
    }

    @Test
    void sameSeedGivesSameMutations() {
        final TestOrder input = order(0, 1, 2, 3, 4, 5, 6, 7);
        final ShiftToBeginningMutation mutation = new ShiftToBeginningMutation(Randomness.random());

        Randomness.random().setSeed(5);
        final int[][] first = new int[10][];
        for (int i = 0; i < first.length; i++) {
            first[i] = mutation.apply(input).getPositions();
        }

        Randomness.random().setSeed(5);
        for (int i = 0; i < first.length; i++) {
            assertArrayEquals(first[i], mutation.apply(input).getPositions());
        }
    }

    private static int indexOf(final int[] array, final int value) {
        for (int i = 0; i < array.length; i++) {
            if (array[i] == value) {
                return i;
            }
        }
        return -1;
    }
}
