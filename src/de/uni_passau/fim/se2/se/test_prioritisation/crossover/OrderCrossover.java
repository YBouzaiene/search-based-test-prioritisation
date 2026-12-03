package de.uni_passau.fim.se2.se.test_prioritisation.crossover;

import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;

import java.util.*;

public class OrderCrossover implements Crossover<TestOrder> {

     /**
     * The internal source of randomness.
     */
    private final Random random;

    /**
     * Creates a new order crossover operator.
     *
     * @param random the internal source of randomness
     */
    public OrderCrossover(final Random random) {
        this.random = random;
    }

    /**
     * Combines two parent encodings to create a new offspring encoding using the order crossover operation.
     * The order crossover corresponds to a two-point crossover where the section between two random indices is copied
     * from the first parent and the remaining alleles are added in the order they appear in the second parent.
     * The resulting children must correspond to a valid test order encoding of size n that represents a permutation of tests
     * where each test value in the range [0, n-1] appears exactly once.
     * <p>
     * Details: two indices {@code a = random.nextInt(n)} and {@code b = random.nextInt(n)} are drawn (in this order);
     * the section is {@code [min(a,b), max(a,b)]} (inclusive, so reversed or equal indices are fine). The child gets
     * the section of the first parent at the same positions. The genes that are not in the section are then taken in
     * the order of the second parent (scanning it from index 0) and put into the free slots of the child from
     * index 0 upwards. Example: {@code [1,2,3,0,4] x [3,0,2,1,4]} with the indices 2 and 3 gives
     * {@code [2,1,3,0,4]}.
     * <p>
     * The parents are never modified; a new {@link TestOrder} with the mutation of the first parent is returned.
     * If both parents are empty, an empty copy is returned without using the source of randomness.
     *
     * @param parent1 the first parent encoding
     * @param parent2 the second parent encoding
     * @return the offspring encoding
     * @throws NullPointerException     if one of the parents is {@code null}
     * @throws IllegalArgumentException if the parents have different sizes
     */
    // LLM-generated, see LLM/06_order_crossover.md
    @Override
    public TestOrder apply(TestOrder parent1, TestOrder parent2) {
        Objects.requireNonNull(parent1, "parent1 must not be null");
        Objects.requireNonNull(parent2, "parent2 must not be null");
        final int size = parent1.size();
        if (parent2.size() != size) {
            throw new IllegalArgumentException(
                    "The parents must have the same size: " + size + " != " + parent2.size());
        }
        if (size == 0) {
            return new TestOrder(parent1.getMutation(), new int[0]);
        }

        final int first = random.nextInt(size);
        final int second = random.nextInt(size);
        final int low = Math.min(first, second);
        final int high = Math.max(first, second);

        final int[] genes1 = parent1.getPositions();
        final int[] genes2 = parent2.getPositions();
        final int[] child = new int[size];
        final boolean[] inSection = new boolean[size];

        // copy the section from the first parent to the same positions
        for (int i = low; i <= high; i++) {
            child[i] = genes1[i];
            inSection[genes1[i]] = true;
        }

        // fill the free slots (0..low-1 and high+1..size-1) with the missing genes in the order of the second parent
        int next = 0;
        for (final int gene : genes2) {
            if (!inSection[gene]) {
                if (next == low) {
                    next = high + 1; // skip the section
                }
                child[next++] = gene;
            }
        }
        return new TestOrder(parent1.getMutation(), child);
    }
}
