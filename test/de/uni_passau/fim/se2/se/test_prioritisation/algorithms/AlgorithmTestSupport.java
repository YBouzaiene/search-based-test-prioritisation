package de.uni_passau.fim.se2.se.test_prioritisation.algorithms;

import de.uni_passau.fim.se2.se.test_prioritisation.crossover.Crossover;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.EncodingGenerator;
import de.uni_passau.fim.se2.se.test_prioritisation.encodings.TestOrder;
import de.uni_passau.fim.se2.se.test_prioritisation.fitness_functions.FitnessFunction;
import de.uni_passau.fim.se2.se.test_prioritisation.mutations.Mutation;
import de.uni_passau.fim.se2.se.test_prioritisation.parent_selection.ParentSelection;
import de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions.MaxFitnessEvaluations;
import de.uni_passau.fim.se2.se.test_prioritisation.stopping_conditions.StoppingCondition;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

import static org.mockito.Mockito.mock;

/**
 * Helpers shared by the tests of the search algorithms. Not a test class itself.
 */
// LLM-generated, see LLM/08_random_algorithms.md
final class AlgorithmTestSupport {

    private AlgorithmTestSupport() {
    }

    @SuppressWarnings("unchecked")
    static Mutation<TestOrder> mockMutation() {
        return mock(Mutation.class);
    }

    static TestOrder order(final int... positions) {
        return new TestOrder(mockMutation(), positions);
    }

    /**
     * A simple deterministic fitness: the first gene of the order (so [2,0,1] is better than [1,2,0]).
     */
    static double firstGene(final TestOrder order) {
        return order.getPositions()[0];
    }

    /**
     * Fitness function that counts how often it was called and delegates to a plain function.
     * {@code minimise} returns the negated value.
     */
    static final class CountingFitness implements FitnessFunction<TestOrder> {
        private final ToDoubleFunction<TestOrder> function;
        int applyCalls = 0;
        int maximiseCalls = 0;
        int minimiseCalls = 0;

        CountingFitness(final ToDoubleFunction<TestOrder> function) {
            this.function = function;
        }

        @Override
        public double applyAsDouble(final TestOrder encoding) {
            applyCalls++;
            return function.applyAsDouble(encoding);
        }

        @Override
        public double maximise(final TestOrder encoding) {
            maximiseCalls++;
            return function.applyAsDouble(encoding);
        }

        @Override
        public double minimise(final TestOrder encoding) {
            minimiseCalls++;
            return -function.applyAsDouble(encoding);
        }

        int totalCalls() {
            return applyCalls + maximiseCalls + minimiseCalls;
        }
    }

    /**
     * Stopping condition that delegates to a {@link MaxFitnessEvaluations} but counts all notifications.
     */
    static final class CountingStop implements StoppingCondition {
        private final MaxFitnessEvaluations delegate;
        int started = 0;
        int notified = 0;

        CountingStop(final int budget) {
            this.delegate = new MaxFitnessEvaluations(budget);
        }

        @Override
        public void notifySearchStarted() {
            started++;
            delegate.notifySearchStarted();
        }

        @Override
        public void notifyFitnessEvaluation() {
            notified++;
            delegate.notifyFitnessEvaluation();
        }

        @Override
        public boolean searchMustStop() {
            return delegate.searchMustStop();
        }

        @Override
        public double getProgress() {
            return delegate.getProgress();
        }
    }

    /**
     * Generator that returns the given orders one after another (cyclic) and counts the calls.
     */
    static final class ScriptedGenerator implements EncodingGenerator<TestOrder> {
        private final List<TestOrder> orders;
        int calls = 0;

        ScriptedGenerator(final List<TestOrder> orders) {
            this.orders = orders;
        }

        @Override
        public TestOrder get() {
            return orders.get(calls++ % orders.size());
        }
    }

    /**
     * Generator that wraps another generator and counts the calls.
     */
    static final class CountingGenerator implements EncodingGenerator<TestOrder> {
        private final EncodingGenerator<TestOrder> delegate;
        int calls = 0;

        CountingGenerator(final EncodingGenerator<TestOrder> delegate) {
            this.delegate = delegate;
        }

        @Override
        public TestOrder get() {
            calls++;
            return delegate.get();
        }
    }

    /**
     * Mutation that returns the given position arrays one after another (cyclic) as new orders that use this
     * mutation again, and records its inputs and outputs.
     */
    static final class ScriptedMutation implements Mutation<TestOrder> {
        private final List<int[]> results;
        final List<TestOrder> inputs = new ArrayList<>();
        final List<TestOrder> outputs = new ArrayList<>();

        ScriptedMutation(final List<int[]> results) {
            this.results = results;
        }

        @Override
        public TestOrder apply(final TestOrder encoding) {
            inputs.add(encoding);
            final TestOrder result = new TestOrder(this, results.get(outputs.size() % results.size()));
            outputs.add(result);
            return result;
        }

        int calls() {
            return outputs.size();
        }
    }

    /**
     * Energy function (for minimisation) that counts how often it was called and delegates to a plain
     * function. {@code minimise} returns the function value itself; the other methods count as "other calls".
     */
    static final class CountingEnergy implements FitnessFunction<TestOrder> {
        private final ToDoubleFunction<TestOrder> function;
        int minimiseCalls = 0;
        int otherCalls = 0;

        CountingEnergy(final ToDoubleFunction<TestOrder> function) {
            this.function = function;
        }

        @Override
        public double applyAsDouble(final TestOrder encoding) {
            otherCalls++;
            return function.applyAsDouble(encoding);
        }

        @Override
        public double maximise(final TestOrder encoding) {
            otherCalls++;
            return function.applyAsDouble(encoding);
        }

        @Override
        public double minimise(final TestOrder encoding) {
            minimiseCalls++;
            return function.applyAsDouble(encoding);
        }
    }

    /**
     * Parent selection that always returns the first individual of the population and records the populations
     * it was called with (as copies of the lists).
     */
    static final class CountingSelection implements ParentSelection<TestOrder> {
        final List<List<TestOrder>> populations = new ArrayList<>();

        @Override
        public TestOrder selectParent(final List<TestOrder> population) {
            populations.add(new ArrayList<>(population));
            return population.get(0);
        }

        int calls() {
            return populations.size();
        }
    }

    /**
     * Crossover that returns a copy of the first parent and counts the calls.
     */
    static final class CountingCrossover implements Crossover<TestOrder> {
        int calls = 0;

        @Override
        public TestOrder apply(final TestOrder parent1, final TestOrder parent2) {
            calls++;
            return parent1.deepCopy();
        }
    }
}
