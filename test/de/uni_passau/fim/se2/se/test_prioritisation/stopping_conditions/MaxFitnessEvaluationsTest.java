package de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// LLM-generated, see LLM/04_max_fitness_evaluations.md
class MaxFitnessEvaluationsTest {

    private static final double DELTA = 1e-12;

    private static void notifyTimes(final StoppingCondition condition, final int times) {
        for (int i = 0; i < times; i++) {
            condition.notifyFitnessEvaluation();
        }
    }

    /**
     * Steps through counts 0..max+2 and checks stop flag and progress against the expected values.
     */
    private static void assertSteps(final int max, final double[] expectedProgress) {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(max);
        for (int count = 0; count < expectedProgress.length; count++) {
            assertEquals(count >= max, condition.searchMustStop(), "stop at count " + count + " (max " + max + ")");
            assertEquals(expectedProgress[count], condition.getProgress(), DELTA,
                    "progress at count " + count + " (max " + max + ")");
            condition.notifyFitnessEvaluation();
        }
    }

    // ---------- constructor ----------

    @Test
    void negativeBudgetIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MaxFitnessEvaluations(-1));
        assertThrows(IllegalArgumentException.class, () -> new MaxFitnessEvaluations(Integer.MIN_VALUE));
    }

    @Test
    void zeroBudgetIsAccepted() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(0);
        assertTrue(condition.searchMustStop());
    }

    // ---------- boundary tests, hand traces ----------

    /**
     * max = 1. count 0: 0 >= 1 false, 0/1 = 0.0. count 1: 1 >= 1 true, 1/1 = 1.0.
     * count 2 is not reachable (saturation): still count 1 -> true, 1.0.
     */
    @Test
    void stepsForBudgetOfOne() {
        assertSteps(1, new double[]{0.0, 1.0, 1.0, 1.0});
    }

    /**
     * max = 2. count 0: false, 0.0. count 1: 1 >= 2 false, 1/2 = 0.5. count 2: true, 1.0.
     * count 3, 4: saturated at 2 -> true, 1.0.
     */
    @Test
    void stepsForBudgetOfTwo() {
        assertSteps(2, new double[]{0.0, 0.5, 1.0, 1.0, 1.0});
    }

    /**
     * max = 5. counts 0..5 -> progress 0, 1/5, 2/5, 3/5, 4/5, 5/5; stop only from count 5 on
     * (count 4: 4 >= 5 false; count 5: 5 >= 5 true). Counts 6, 7 are saturated at 5.
     */
    @Test
    void stepsForBudgetOfFive() {
        assertSteps(5, new double[]{0.0, 0.2, 0.4, 0.6, 0.8, 1.0, 1.0, 1.0});
    }

    @Test
    void doesNotStopOneEvaluationBeforeTheBudgetAndStopsExactlyAtTheBudget() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(100);
        notifyTimes(condition, 99);
        assertFalse(condition.searchMustStop());
        assertEquals(0.99, condition.getProgress(), DELTA);
        condition.notifyFitnessEvaluation();
        assertTrue(condition.searchMustStop());
        assertEquals(1.0, condition.getProgress(), DELTA);
    }

    // ---------- zero budget ----------

    @Test
    void zeroBudgetStopsImmediatelyWithFullProgress() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(0);
        assertTrue(condition.searchMustStop());
        assertEquals(1.0, condition.getProgress(), 0.0);
    }

    @Test
    void zeroBudgetStaysExhaustedAfterNotificationsAndRestart() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(0);
        notifyTimes(condition, 3);
        assertTrue(condition.searchMustStop());
        assertEquals(1.0, condition.getProgress(), 0.0);
        condition.notifySearchStarted();
        assertTrue(condition.searchMustStop());
        assertEquals(1.0, condition.getProgress(), 0.0);
    }

    // ---------- fresh instance ----------

    @Test
    void freshInstanceHasNoProgressAndDoesNotStop() {
        for (final int max : new int[]{1, 2, 5, 1000, Integer.MAX_VALUE}) {
            final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(max);
            assertFalse(condition.searchMustStop(), "max " + max);
            assertEquals(0.0, condition.getProgress(), 0.0, "max " + max);
        }
    }

    // ---------- reset ----------

    @Test
    void notifySearchStartedResetsTheBudgetAfterExhaustion() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(3);
        notifyTimes(condition, 5);
        assertTrue(condition.searchMustStop());

        condition.notifySearchStarted();

        assertFalse(condition.searchMustStop());
        assertEquals(0.0, condition.getProgress(), 0.0);
        // the full budget is available again: exhausted after exactly 3 evaluations
        notifyTimes(condition, 2);
        assertFalse(condition.searchMustStop());
        condition.notifyFitnessEvaluation();
        assertTrue(condition.searchMustStop());
    }

    @Test
    void notifySearchStartedResetsPartiallyConsumedBudget() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(4);
        notifyTimes(condition, 3);
        assertEquals(0.75, condition.getProgress(), DELTA);

        condition.notifySearchStarted();

        assertEquals(0.0, condition.getProgress(), 0.0);
        assertFalse(condition.searchMustStop());
    }

    @Test
    void notifySearchStartedOnFreshInstanceChangesNothing() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(2);
        condition.notifySearchStarted();
        assertFalse(condition.searchMustStop());
        assertEquals(0.0, condition.getProgress(), 0.0);
    }

    // ---------- saturation ----------

    @Test
    void extraNotificationsKeepProgressAtOne() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(10);
        notifyTimes(condition, 10);
        assertEquals(1.0, condition.getProgress(), 0.0);
        notifyTimes(condition, 25);
        assertEquals(1.0, condition.getProgress(), 0.0);
        assertTrue(condition.searchMustStop());
    }

    @Test
    void extraNotificationsDoNotConsumeTheNextRunsBudget() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(2);
        notifyTimes(condition, 50);
        condition.notifySearchStarted();
        notifyTimes(condition, 1);
        assertFalse(condition.searchMustStop());
        assertEquals(0.5, condition.getProgress(), DELTA);
    }

    // ---------- exact fractions ----------

    @Test
    void progressIsExactlyHalfAtHalfTheBudget() {
        final MaxFitnessEvaluations small = new MaxFitnessEvaluations(10);
        notifyTimes(small, 5);
        assertEquals(0.5, small.getProgress(), 0.0);

        final MaxFitnessEvaluations large = new MaxFitnessEvaluations(1000);
        notifyTimes(large, 500);
        assertEquals(0.5, large.getProgress(), 0.0);
        assertFalse(large.searchMustStop());
    }

    @Test
    void progressIsAFractionOfTheBudgetNotOfTheEvaluations() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(4);
        notifyTimes(condition, 1);
        assertEquals(0.25, condition.getProgress(), 0.0);
        notifyTimes(condition, 1);
        assertEquals(0.5, condition.getProgress(), 0.0);
        notifyTimes(condition, 1);
        assertEquals(0.75, condition.getProgress(), 0.0);
    }

    // ---------- large budget ----------

    /**
     * max = Integer.MAX_VALUE: one evaluation gives 1 / 2147483647.0 which lies strictly between 0 and 1.
     */
    @Test
    void hugeBudgetDoesNotOverflow() {
        final MaxFitnessEvaluations condition = new MaxFitnessEvaluations(Integer.MAX_VALUE);
        notifyTimes(condition, 3);
        assertFalse(condition.searchMustStop());
        assertEquals(3.0 / Integer.MAX_VALUE, condition.getProgress(), 0.0);
        assertTrue(condition.getProgress() > 0.0);
        assertTrue(condition.getProgress() < 1.0);
    }

    // ---------- independence, interface ----------

    @Test
    void instancesDoNotShareState() {
        final MaxFitnessEvaluations first = new MaxFitnessEvaluations(2);
        final MaxFitnessEvaluations second = new MaxFitnessEvaluations(2);
        notifyTimes(first, 2);
        assertTrue(first.searchMustStop());
        assertFalse(second.searchMustStop());
        assertEquals(0.0, second.getProgress(), 0.0);
    }

    @Test
    void worksThroughTheStoppingConditionInterface() {
        final StoppingCondition condition = new MaxFitnessEvaluations(2);
        condition.notifySearchStarted();
        condition.notifyFitnessEvaluation();
        assertFalse(condition.searchMustStop());
        condition.notifyFitnessEvaluation();
        assertTrue(condition.searchMustStop());
    }
}
