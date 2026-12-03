package de.uni_passau.fim.se2.se.test_prioritisation.encodings;

import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

// LLM-generated, see LLM/01_test_order.md
class TestOrderTest {

    @SuppressWarnings("unchecked")
    private static Mutation<TestOrder> mutation() {
        return mock(Mutation.class);
    }

    // ---------- isValid ----------

    @Test
    void isValidAcceptsIdentityAndPermutations() {
        assertTrue(TestOrder.isValid(new int[]{0, 1, 2, 3}));
        assertTrue(TestOrder.isValid(new int[]{3, 2, 1, 0}));
        assertTrue(TestOrder.isValid(new int[]{2, 0, 3, 1}));
    }

    @Test
    void isValidAcceptsSingleElement() {
        assertTrue(TestOrder.isValid(new int[]{0}));
    }

    @Test
    void isValidAcceptsEmptyArray() {
        assertTrue(TestOrder.isValid(new int[0]));
    }

    @Test
    void isValidRejectsNull() {
        assertFalse(TestOrder.isValid(null));
    }

    @Test
    void isValidRejectsSingleElementOutOfRange() {
        assertFalse(TestOrder.isValid(new int[]{1}));
        assertFalse(TestOrder.isValid(new int[]{-1}));
    }

    @Test
    void isValidRejectsValueEqualToLength() {
        // upper boundary: n is out of range, n-1 is not
        assertFalse(TestOrder.isValid(new int[]{0, 2}));
        assertFalse(TestOrder.isValid(new int[]{1, 2, 3}));
        assertFalse(TestOrder.isValid(new int[]{3, 0, 1}));
    }

    @Test
    void isValidRejectsNegativeValues() {
        assertFalse(TestOrder.isValid(new int[]{-1, 0}));
        assertFalse(TestOrder.isValid(new int[]{0, -1}));
        assertFalse(TestOrder.isValid(new int[]{1, 0, -2}));
    }

    @Test
    void isValidAcceptsZeroAsLowerBoundary() {
        assertTrue(TestOrder.isValid(new int[]{1, 0}));
    }

    @Test
    void isValidRejectsDuplicates() {
        assertFalse(TestOrder.isValid(new int[]{0, 0}));
        assertFalse(TestOrder.isValid(new int[]{1, 1, 0}));
        assertFalse(TestOrder.isValid(new int[]{0, 1, 2, 2}));
        assertFalse(TestOrder.isValid(new int[]{2, 1, 0, 2}));
    }

    @Test
    void isValidRejectsLargeValues() {
        assertFalse(TestOrder.isValid(new int[]{0, Integer.MAX_VALUE}));
        assertFalse(TestOrder.isValid(new int[]{Integer.MIN_VALUE}));
    }

    // ---------- constructor ----------

    @Test
    void constructorRejectsNullPositions() {
        final Mutation<TestOrder> mutation = mutation();
        assertThrows(NullPointerException.class, () -> new TestOrder(mutation, null));
    }

    @Test
    void constructorRejectsNullMutation() {
        final int[] positions = {0, 1};
        assertThrows(NullPointerException.class, () -> new TestOrder(null, positions));
    }

    @Test
    void constructorRejectsInvalidPositions() {
        final Mutation<TestOrder> mutation = mutation();
        assertThrows(IllegalArgumentException.class, () -> new TestOrder(mutation, new int[]{0, 0}));
        assertThrows(IllegalArgumentException.class, () -> new TestOrder(mutation, new int[]{1, 2}));
        assertThrows(IllegalArgumentException.class, () -> new TestOrder(mutation, new int[]{-1, 0}));
    }

    @Test
    void constructorAcceptsEmptyPositions() {
        final TestOrder order = new TestOrder(mutation(), new int[0]);
        assertEquals(0, order.size());
        assertEquals(0, order.getPositions().length);
    }

    @Test
    void constructorStoresPositionsAndMutation() {
        final Mutation<TestOrder> mutation = mutation();
        final TestOrder order = new TestOrder(mutation, new int[]{2, 0, 1});
        assertArrayEquals(new int[]{2, 0, 1}, order.getPositions());
        assertSame(mutation, order.getMutation());
    }

    @Test
    void constructorCopiesTheGivenArray() {
        final int[] positions = {0, 1, 2};
        final TestOrder order = new TestOrder(mutation(), positions);
        positions[0] = 2;
        positions[2] = 0;
        assertArrayEquals(new int[]{0, 1, 2}, order.getPositions());
        assertNotSame(positions, order.getPositions());
    }

    // ---------- deepCopy ----------

    @Test
    void deepCopyHasEqualContentsButDifferentIdentity() {
        final TestOrder order = new TestOrder(mutation(), new int[]{3, 1, 0, 2});
        final TestOrder copy = order.deepCopy();
        assertNotSame(order, copy);
        assertNotSame(order.getPositions(), copy.getPositions());
        assertArrayEquals(order.getPositions(), copy.getPositions());
        assertEquals(order.size(), copy.size());
    }

    @Test
    void deepCopyKeepsTheSameMutationInstance() {
        final Mutation<TestOrder> mutation = mutation();
        final TestOrder copy = new TestOrder(mutation, new int[]{1, 0}).deepCopy();
        assertSame(mutation, copy.getMutation());
    }

    @Test
    void modifyingTheCopyDoesNotAffectTheOriginal() {
        final TestOrder order = new TestOrder(mutation(), new int[]{0, 1, 2});
        final TestOrder copy = order.deepCopy();
        copy.getPositions()[0] = 2;
        copy.getPositions()[2] = 0;
        assertArrayEquals(new int[]{0, 1, 2}, order.getPositions());
        assertArrayEquals(new int[]{2, 1, 0}, copy.getPositions());
    }

    @Test
    void deepCopyOfEmptyOrderIsEmpty() {
        assertEquals(0, new TestOrder(mutation(), new int[0]).deepCopy().size());
    }

    // ---------- size / self ----------

    @Test
    void sizeReturnsNumberOfTests() {
        assertEquals(0, new TestOrder(mutation(), new int[0]).size());
        assertEquals(1, new TestOrder(mutation(), new int[]{0}).size());
        assertEquals(4, new TestOrder(mutation(), new int[]{0, 1, 2, 3}).size());
    }

    @Test
    void selfReturnsThis() {
        final TestOrder order = new TestOrder(mutation(), new int[]{0});
        assertSame(order, order.self());
    }
}
