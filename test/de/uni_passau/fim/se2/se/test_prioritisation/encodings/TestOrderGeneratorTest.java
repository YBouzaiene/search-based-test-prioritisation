package de.uni_passau.fim.se2.se.test_prioritisation.encodings;

import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// LLM-generated, see LLM/02_generator_and_dof.md
class TestOrderGeneratorTest {

    @SuppressWarnings("unchecked")
    private static Mutation<TestOrder> mutation() {
        return mock(Mutation.class);
    }

    /**
     * The global source of randomness cannot be saved and restored exactly, so it is re-seeded
     * with a fresh value after every test to not leak a fixed seed into other tests.
     */
    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    // ---------- constructor ----------

    @Test
    void constructorRejectsNullRandom() {
        final Mutation<TestOrder> mutation = mutation();
        assertThrows(NullPointerException.class, () -> new TestOrderGenerator(null, mutation, 3));
    }

    @Test
    void constructorRejectsNullMutation() {
        final Random random = mock(Random.class);
        assertThrows(NullPointerException.class, () -> new TestOrderGenerator(random, null, 3));
    }

    @Test
    void constructorRejectsNegativeNumberOfTests() {
        final Random random = mock(Random.class);
        final Mutation<TestOrder> mutation = mutation();
        assertThrows(IllegalArgumentException.class, () -> new TestOrderGenerator(random, mutation, -1));
        assertThrows(IllegalArgumentException.class, () -> new TestOrderGenerator(random, mutation, Integer.MIN_VALUE));
    }

    @Test
    void constructorAcceptsZeroTests() {
        final TestOrderGenerator generator = new TestOrderGenerator(mock(Random.class), mutation(), 0);
        assertEquals(0, generator.get().size());
    }

    // ---------- exact results with a mocked Random ----------

    /**
     * Hand trace, n = 4, start [0,1,2,3]:
     * i=3: nextInt(4)=1 -> swap(3,1) -> [0,3,2,1]
     * i=2: nextInt(3)=0 -> swap(2,0) -> [2,3,0,1]
     * i=1: nextInt(2)=1 -> swap(1,1) -> [2,3,0,1]
     */
    @Test
    void getProducesExpectedPermutationForScriptedRandom() {
        final Random random = mock(Random.class);
        when(random.nextInt(4)).thenReturn(1);
        when(random.nextInt(3)).thenReturn(0);
        when(random.nextInt(2)).thenReturn(1);

        final TestOrder order = new TestOrderGenerator(random, mutation(), 4).get();

        assertArrayEquals(new int[]{2, 3, 0, 1}, order.getPositions());
        verify(random).nextInt(4);
        verify(random).nextInt(3);
        verify(random).nextInt(2);
        verifyNoMoreInteractions(random);
    }

    /**
     * Hand trace, n = 4, every draw is 0:
     * i=3: swap(3,0) -> [3,1,2,0]
     * i=2: swap(2,0) -> [2,1,3,0]
     * i=1: swap(1,0) -> [1,2,3,0]
     */
    @Test
    void getProducesExpectedPermutationWhenRandomAlwaysReturnsZero() {
        final Random random = mock(Random.class);
        when(random.nextInt(anyInt())).thenReturn(0);

        final TestOrder order = new TestOrderGenerator(random, mutation(), 4).get();

        assertArrayEquals(new int[]{1, 2, 3, 0}, order.getPositions());
    }

    /**
     * Drawing the largest possible index (j = i) in every step keeps every element in place.
     */
    @Test
    void getProducesIdentityWhenRandomAlwaysReturnsUpperBound() {
        final Random random = mock(Random.class);
        when(random.nextInt(anyInt())).thenAnswer(invocation -> invocation.getArgument(0, Integer.class) - 1);

        final TestOrder order = new TestOrderGenerator(random, mutation(), 5).get();

        assertArrayEquals(new int[]{0, 1, 2, 3, 4}, order.getPositions());
    }

    @Test
    void getWithTwoTestsSwapsOnlyIfRandomReturnsZero() {
        final Random swapping = mock(Random.class);
        when(swapping.nextInt(2)).thenReturn(0);
        assertArrayEquals(new int[]{1, 0}, new TestOrderGenerator(swapping, mutation(), 2).get().getPositions());

        final Random keeping = mock(Random.class);
        when(keeping.nextInt(2)).thenReturn(1);
        assertArrayEquals(new int[]{0, 1}, new TestOrderGenerator(keeping, mutation(), 2).get().getPositions());
    }

    // ---------- sizes 0 and 1 ----------

    @Test
    void getWithZeroTestsReturnsEmptyOrderWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final TestOrder order = new TestOrderGenerator(random, mutation(), 0).get();
        assertEquals(0, order.size());
        verifyNoInteractions(random);
    }

    @Test
    void getWithOneTestReturnsSingletonWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final TestOrder order = new TestOrderGenerator(random, mutation(), 1).get();
        assertArrayEquals(new int[]{0}, order.getPositions());
        verifyNoInteractions(random);
    }

    // ---------- mutation, identity ----------

    @Test
    void generatedOrdersUseTheGivenMutationInstance() {
        final Mutation<TestOrder> mutation = mutation();
        final TestOrderGenerator generator = new TestOrderGenerator(mock(Random.class), mutation, 3);
        assertSame(mutation, generator.get().getMutation());
        assertSame(mutation, generator.get().getMutation());
    }

    @Test
    void everyCallReturnsANewOrderWithItsOwnArray() {
        final TestOrderGenerator generator = new TestOrderGenerator(mock(Random.class), mutation(), 4);
        final TestOrder first = generator.get();
        final TestOrder second = generator.get();
        assertNotSame(first, second);
        assertNotSame(first.getPositions(), second.getPositions());
        first.getPositions()[0] = -1; // modifying one must not influence the other
        assertTrue(TestOrder.isValid(second.getPositions()));
    }

    // ---------- real randomness ----------

    @Test
    void generatedOrdersAreValidPermutationsOfTheRequestedSize() {
        Randomness.random().setSeed(42);
        for (int n = 0; n <= 60; n++) {
            final TestOrderGenerator generator = new TestOrderGenerator(Randomness.random(), mutation(), n);
            for (int repetition = 0; repetition < 5; repetition++) {
                final TestOrder order = generator.get();
                assertEquals(n, order.size());
                assertTrue(TestOrder.isValid(order.getPositions()));
            }
        }
    }

    @Test
    void sameSeedGivesSameSequenceOfOrders() {
        final TestOrderGenerator generator = new TestOrderGenerator(Randomness.random(), mutation(), 12);

        Randomness.random().setSeed(7);
        final int[][] first = new int[10][];
        for (int i = 0; i < first.length; i++) {
            first[i] = generator.get().getPositions();
        }

        Randomness.random().setSeed(7);
        for (int i = 0; i < first.length; i++) {
            assertArrayEquals(first[i], generator.get().getPositions());
        }
    }

    @Test
    void allPermutationsOfThreeTestsOccur() {
        Randomness.random().setSeed(123);
        final TestOrderGenerator generator = new TestOrderGenerator(Randomness.random(), mutation(), 3);
        final Set<String> seen = new HashSet<>();
        for (int i = 0; i < 3000; i++) {
            seen.add(Arrays.toString(generator.get().getPositions()));
        }
        assertEquals(6, seen.size());
    }

    @Test
    void everyTestOccursAtEveryPositionForFiveTests() {
        Randomness.random().setSeed(99);
        final TestOrderGenerator generator = new TestOrderGenerator(Randomness.random(), mutation(), 5);
        final boolean[][] occurred = new boolean[5][5];
        for (int i = 0; i < 2000; i++) {
            final int[] positions = generator.get().getPositions();
            for (int index = 0; index < positions.length; index++) {
                occurred[index][positions[index]] = true;
            }
        }
        for (final boolean[] row : occurred) {
            for (final boolean value : row) {
                assertTrue(value);
            }
        }
    }
}
