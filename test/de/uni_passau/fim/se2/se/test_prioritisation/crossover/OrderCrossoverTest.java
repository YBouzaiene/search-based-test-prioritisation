package de.uni_passau.fim.se2.se.test_prioritisation.crossover;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrderGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import de.uni_passau.fim.se2.se.test_prioritisation.utils.Randomness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// LLM-generated, see LLM/06_order_crossover.md
class OrderCrossoverTest {

    @SuppressWarnings("unchecked")
    private static Mutation<TestOrder> mutation() {
        return mock(Mutation.class);
    }

    private static TestOrder order(final int... positions) {
        return new TestOrder(mutation(), positions);
    }

    private static TestOrder orderWith(final Mutation<TestOrder> mutation, final int... positions) {
        return new TestOrder(mutation, positions);
    }

    /**
     * A mocked random that answers the first call of {@code nextInt(bound)} with {@code first}
     * and the second one with {@code second}.
     */
    private static Random scripted(final int bound, final int first, final int second) {
        final Random random = mock(Random.class);
        when(random.nextInt(bound)).thenReturn(first, second);
        return random;
    }

    private static int[] cross(final int[] parent1, final int[] parent2, final int first, final int second) {
        final Random random = scripted(parent1.length, first, second);
        return new OrderCrossover(random).apply(order(parent1), order(parent2)).getPositions();
    }

    /**
     * The global source of randomness cannot be restored exactly, so it is re-seeded with a fresh value
     * after every test to not leak a fixed seed into other tests.
     */
    @AfterEach
    void reseedGlobalRandomness() {
        Randomness.random().setSeed(System.nanoTime());
    }

    // ---------- assignment example ----------

    /**
     * parent1 = [1,2,3,0,4], parent2 = [3,0,2,1,4], draws 2 and 3 -> section [2,3].
     * child[2] = 3, child[3] = 0; used = {3,0}.
     * Scan parent2: 3 used, 0 used, 2 -> next = 0 (not the section start 2) -> child[0] = 2;
     * 1 -> child[1] = 1; next = 2 = low, so skip to high + 1 = 4; 4 -> child[4] = 4.
     * child = [2,1,3,0,4].
     */
    @Test
    void assignmentExample() {
        final Random random = scripted(5, 2, 3);

        final TestOrder child = new OrderCrossover(random)
                .apply(order(1, 2, 3, 0, 4), order(3, 0, 2, 1, 4));

        assertArrayEquals(new int[]{2, 1, 3, 0, 4}, child.getPositions());
        verify(random, times(2)).nextInt(5);
        verifyNoMoreInteractions(random);
    }

    /**
     * Draws 3 and 2 -> low = 2, high = 3: the same section as above, hence the same child [2,1,3,0,4].
     */
    @Test
    void reversedIndicesGiveTheSameResult() {
        assertArrayEquals(new int[]{2, 1, 3, 0, 4},
                cross(new int[]{1, 2, 3, 0, 4}, new int[]{3, 0, 2, 1, 4}, 3, 2));
    }

    // ---------- equal indices, boundaries ----------

    /**
     * parent1 = [1,2,3,0,4], parent2 = [3,0,2,1,4], draws 2 and 2 -> section [2,2].
     * child[2] = 3; used = {3}. Scan parent2: 3 used; 0 -> child[0]; 2 -> child[1];
     * 1 -> next = 2 = low, skip to 3 -> child[3] = 1; 4 -> child[4].
     * child = [0,2,3,1,4].
     */
    @Test
    void equalIndicesCopyASingleGene() {
        assertArrayEquals(new int[]{0, 2, 3, 1, 4},
                cross(new int[]{1, 2, 3, 0, 4}, new int[]{3, 0, 2, 1, 4}, 2, 2));
    }

    /**
     * Full range (0, 4): the whole child comes from parent1, nothing is left to fill.
     */
    @Test
    void fullRangeGivesACopyOfTheFirstParent() {
        final int[] parent1 = {1, 2, 3, 0, 4};
        final TestOrder first = order(parent1);
        final Random random = scripted(5, 0, 4);

        final TestOrder child = new OrderCrossover(random).apply(first, order(4, 3, 2, 1, 0));

        assertArrayEquals(parent1, child.getPositions());
        assertNotSame(first, child);
        assertNotSame(first.getPositions(), child.getPositions());
    }

    /**
     * Full range with reversed draws (4, 0) gives the same result.
     */
    @Test
    void fullRangeWithReversedIndices() {
        assertArrayEquals(new int[]{1, 2, 3, 0, 4},
                cross(new int[]{1, 2, 3, 0, 4}, new int[]{4, 3, 2, 1, 0}, 4, 0));
    }

    /**
     * parent1 = [0,1,2,3,4], parent2 = [4,3,2,1,0], section [0,0]: child[0] = 0; used = {0}.
     * Scan parent2: 4 -> next = 0 = low, skip to 1 -> child[1] = 4; 3 -> child[2]; 2 -> child[3];
     * 1 -> child[4]; 0 used. child = [0,4,3,2,1].
     */
    @Test
    void singleGeneSectionAtTheBeginning() {
        assertArrayEquals(new int[]{0, 4, 3, 2, 1},
                cross(new int[]{0, 1, 2, 3, 4}, new int[]{4, 3, 2, 1, 0}, 0, 0));
    }

    /**
     * Same parents, section [4,4]: child[4] = 4; used = {4}.
     * Scan parent2: 4 used; 3 -> child[0]; 2 -> child[1]; 1 -> child[2]; 0 -> child[3].
     * child = [3,2,1,0,4].
     */
    @Test
    void singleGeneSectionAtTheEnd() {
        assertArrayEquals(new int[]{3, 2, 1, 0, 4},
                cross(new int[]{0, 1, 2, 3, 4}, new int[]{4, 3, 2, 1, 0}, 4, 4));
    }

    /**
     * Section [0,2] of [0,1,2,3,4] x [4,3,2,1,0]: child[0..2] = [0,1,2]; used = {0,1,2}.
     * Scan parent2: 4 -> next = 0 = low, skip to 3 -> child[3] = 4; 3 -> child[4] = 3; 2,1,0 used.
     * child = [0,1,2,4,3].
     */
    @Test
    void sectionAtTheBeginningLeavesTheRemainingGenesInParentTwoOrder() {
        assertArrayEquals(new int[]{0, 1, 2, 4, 3},
                cross(new int[]{0, 1, 2, 3, 4}, new int[]{4, 3, 2, 1, 0}, 0, 2));
    }

    /**
     * Section [2,4] of [0,1,2,3,4] x [4,3,2,1,0]: child[2..4] = [2,3,4]; used = {2,3,4}.
     * Scan parent2: 4,3,2 used; 1 -> child[0] = 1; 0 -> child[1] = 0. child = [1,0,2,3,4].
     */
    @Test
    void sectionAtTheEndFillsTheFrontInParentTwoOrder() {
        assertArrayEquals(new int[]{1, 0, 2, 3, 4},
                cross(new int[]{0, 1, 2, 3, 4}, new int[]{4, 3, 2, 1, 0}, 2, 4));
    }

    /**
     * Section [1,3] of [0,1,2,3,4,5] x [5,4,3,2,1,0]: child[1..3] = [1,2,3]; used = {1,2,3}.
     * Scan parent2: 5 -> next = 0 -> child[0] = 5; 4 -> next = 1 = low, skip to 4 -> child[4] = 4;
     * 3,2,1 used; 0 -> child[5] = 0. child = [5,1,2,3,4,0].
     */
    @Test
    void sectionInTheMiddleHasFreeSlotsOnBothSides() {
        assertArrayEquals(new int[]{5, 1, 2, 3, 4, 0},
                cross(new int[]{0, 1, 2, 3, 4, 5}, new int[]{5, 4, 3, 2, 1, 0}, 1, 3));
    }

    // ---------- identical parents ----------

    /**
     * With identical parents the child equals the parents for every section, because the missing genes are
     * filled in the same order in which they occur in the first parent. Example [2,0,3,1,4], section [1,2]:
     * child[1..2] = [0,3]; scan: 2 -> child[0]; 0,3 used; 1 -> next = 1 = low, skip to 3 -> child[3] = 1;
     * 4 -> child[4]. child = [2,0,3,1,4].
     */
    @Test
    void identicalParentsGiveTheSameOrderForEverySection() {
        final int[] parent = {2, 0, 3, 1, 4};
        for (int low = 0; low < parent.length; low++) {
            for (int high = low; high < parent.length; high++) {
                assertArrayEquals(parent, cross(parent, parent, low, high), "section [" + low + "," + high + "]");
                assertArrayEquals(parent, cross(parent, parent, high, low), "section [" + high + "," + low + "]");
            }
        }
    }

    // ---------- n = 0, n = 1 ----------

    @Test
    void emptyParentsGiveAnEmptyCopyWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final Mutation<TestOrder> mutation = mutation();
        final TestOrder first = orderWith(mutation);

        final TestOrder child = new OrderCrossover(random).apply(first, order());

        assertEquals(0, child.size());
        assertNotSame(first, child);
        assertSame(mutation, child.getMutation());
        verifyNoInteractions(random);
    }

    /**
     * n = 1: nextInt(1) is drawn twice (the unstubbed mock answers 0), section [0,0], child = [0].
     */
    @Test
    void singleGeneParentsUseTheNormalPath() {
        final Random random = mock(Random.class);

        final TestOrder child = new OrderCrossover(random).apply(order(0), order(0));

        assertArrayEquals(new int[]{0}, child.getPositions());
        verify(random, times(2)).nextInt(1);
        verifyNoMoreInteractions(random);
    }

    // ---------- random calls ----------

    @Test
    void drawsTwoIndicesWithTheParentSizeAsBound() {
        final Random random = mock(Random.class);
        new OrderCrossover(random).apply(order(0, 1, 2, 3, 4, 5, 6, 7), order(7, 6, 5, 4, 3, 2, 1, 0));
        verify(random, times(2)).nextInt(8);
        verifyNoMoreInteractions(random);
    }

    // ---------- parents, mutation ----------

    @Test
    void parentsAreNotModified() {
        final TestOrder parent1 = order(1, 2, 3, 0, 4);
        final TestOrder parent2 = order(3, 0, 2, 1, 4);
        final int[] backing1 = parent1.getPositions();
        final int[] backing2 = parent2.getPositions();

        final TestOrder child = new OrderCrossover(scripted(5, 2, 3)).apply(parent1, parent2);

        assertArrayEquals(new int[]{1, 2, 3, 0, 4}, parent1.getPositions());
        assertArrayEquals(new int[]{3, 0, 2, 1, 4}, parent2.getPositions());
        assertSame(backing1, parent1.getPositions());
        assertSame(backing2, parent2.getPositions());
        assertNotSame(backing1, child.getPositions());
        assertNotSame(backing2, child.getPositions());
        assertNotSame(parent1, child);
        assertNotSame(parent2, child);
    }

    @Test
    void childUsesTheMutationOfTheFirstParent() {
        final Mutation<TestOrder> mutation1 = mutation();
        final Mutation<TestOrder> mutation2 = mutation();
        final TestOrder parent1 = orderWith(mutation1, 1, 2, 3, 0, 4);
        final TestOrder parent2 = orderWith(mutation2, 3, 0, 2, 1, 4);

        final TestOrder child = new OrderCrossover(scripted(5, 2, 3)).apply(parent1, parent2);

        assertSame(mutation1, child.getMutation());
        assertNotSame(mutation2, child.getMutation());
    }

    // ---------- argument checks ----------

    @Test
    void sizeMismatchThrowsIllegalArgumentExceptionWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final OrderCrossover crossover = new OrderCrossover(random);
        final TestOrder three = order(0, 1, 2);
        final TestOrder two = order(1, 0);

        assertThrows(IllegalArgumentException.class, () -> crossover.apply(three, two));
        assertThrows(IllegalArgumentException.class, () -> crossover.apply(two, three));
        assertThrows(IllegalArgumentException.class, () -> crossover.apply(order(), three));
        verifyNoInteractions(random);
    }

    @Test
    void nullParentsThrowNullPointerExceptionWithoutUsingRandomness() {
        final Random random = mock(Random.class);
        final OrderCrossover crossover = new OrderCrossover(random);
        final TestOrder parent = order(0, 1);

        assertThrows(NullPointerException.class, () -> crossover.apply(null, parent));
        assertThrows(NullPointerException.class, () -> crossover.apply(parent, null));
        assertThrows(NullPointerException.class, () -> crossover.apply(null, null));
        verifyNoInteractions(random);
    }

    // ---------- real randomness ----------

    /**
     * Uses a mock that delegates to the global randomness but records the drawn indices, so that the
     * section is known: the child must be a valid permutation, child[lo..hi] == parent1[lo..hi] and the
     * remaining genes must appear in the order of parent2 in the free slots.
     */
    @Test
    void seededLoopProducesValidChildrenWithTheSectionOfParentOne() {
        Randomness.random().setSeed(4711);
        for (int n = 1; n <= 30; n++) {
            final List<Integer> drawn = new ArrayList<>();
            final Random recording = mock(Random.class);
            when(recording.nextInt(anyInt())).thenAnswer(invocation -> {
                final int value = Randomness.random().nextInt(invocation.getArgument(0, Integer.class));
                drawn.add(value);
                return value;
            });
            final TestOrderGenerator generator = new TestOrderGenerator(Randomness.random(), mutation(), n);
            final OrderCrossover crossover = new OrderCrossover(recording);

            for (int repetition = 0; repetition < 50; repetition++) {
                drawn.clear();
                final TestOrder parent1 = generator.get();
                final TestOrder parent2 = generator.get();
                final int[] before1 = parent1.getPositions().clone();
                final int[] before2 = parent2.getPositions().clone();

                final int[] child = crossover.apply(parent1, parent2).getPositions();

                assertEquals(2, drawn.size());
                final int low = Math.min(drawn.get(0), drawn.get(1));
                final int high = Math.max(drawn.get(0), drawn.get(1));

                assertEquals(n, child.length);
                assertTrue(TestOrder.isValid(child));
                assertArrayEquals(before1, parent1.getPositions());
                assertArrayEquals(before2, parent2.getPositions());

                final Set<Integer> section = new HashSet<>();
                for (int i = low; i <= high; i++) {
                    assertEquals(before1[i], child[i]);
                    section.add(before1[i]);
                }
                final List<Integer> expectedRest = new ArrayList<>();
                for (final int gene : before2) {
                    if (!section.contains(gene)) {
                        expectedRest.add(gene);
                    }
                }
                final List<Integer> actualRest = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    if (i < low || i > high) {
                        actualRest.add(child[i]);
                    }
                }
                assertEquals(expectedRest, actualRest);
            }
        }
    }
}
