# 10 – SimpleGeneticAlgorithm and its tests

Files: `src/.../algorithms/SimpleGeneticAlgorithm.java`, `test/.../algorithms/SimpleGeneticAlgorithmTest.java`,
`test/.../algorithms/AlgorithmTestSupport.java` (`CountingSelection`, `CountingCrossover`),
`test/.../algorithms/AlgorithmQualityTest.java`

## Prompt

Steps 9 and 10 together (this file: step 10, SimpleGeneticAlgorithm). Same rules as above.

SimpleGeneticAlgorithm spec:
- Constants (initial): POPULATION_SIZE = 20, ELITE_COUNT = 2, CROSSOVER_PROBABILITY = 0.8, default tournament size 5 from
  the builder. requireNonNull on all 6 constructor args.
- findSolution: notifySearchStarted(); build the initial population with generator.get(), evaluating each with
  maximise and notifying, while !searchMustStop() (always create at least one individual so budget 0 still returns a
  valid order). Generation loop while !searchMustStop(): sort a copy by fitness descending; copy the top ELITE_COUNT
  unchanged (deepCopy, cached fitness, not re-evaluated, not charged); fill the remaining slots, checking
  !searchMustStop() before each child: p1 = selection.selectParent(population); with probability CROSSOVER_PROBABILITY
  (random.nextDouble() < p) p2 = selectParent, child = crossover.apply(p1, p2).mutate(); otherwise child =
  p1.deepCopy().mutate(); evaluate, notify, update best (strict >). A partial generation at budget end is dropped;
  return the best ever seen. Never exceed the budget.

Tests: counting fitness and real MaxFitnessEvaluations; exactly budget evaluations (budgets 1, 5, 19, 20, 21, 25, 100,
1000); mocked Random nextDouble 0.0 (always crossover, selectParent twice per child) and 0.99 (never crossover);
population inputs not mutated; repeated runs independent; quality on the Lift matrix (30 seeded runs, budget 1000):
GA mean >= RS mean.

## Answer

- `SimpleGeneticAlgorithm`: constants 20 / 2 / 0.8; `requireNonNull` for all six arguments; a private `Individual`
  holder (encoding + cached fitness). `findSolution`: initial population while `!searchMustStop()` (each individual
  evaluated with `maximise` and reported; if nothing was created, one unevaluated generated individual is returned);
  then generations: a stable descending sort of a copy, `deepCopy` of the two best with their cached fitness first, then
  children (`selectParent`, `nextDouble() < 0.8` decides between `crossover.apply(p1, p2).mutate()` and
  `p1.deepCopy().mutate()`), each evaluated, reported and compared with the best ever seen using strict `>`; the budget
  is checked before every child; the new population replaces the old one; the best ever seen is returned.
- Tests (traces in the test Javadocs): exactly `budget` evaluations / notifications for budgets 1, 5, 19, 20, 21, 25, 100,
  1000 and `min(budget, 20)` generated individuals; budget 0; always crossover (5 crossovers, 10 selections, 5
  mutations for 5 children), never crossover (0 crossovers, 5 selections), the boundary draws 0.79 and 0.8; elites are
  deep copies of the two best individuals at the front of the next population and are not evaluated again (budget 39 =
  20 + 18 + 1: 19 selection calls); the initial individuals are never modified in place; the best of the initial
  population and a better child are returned, ties keep the first; independent repeated runs with a full budget each;
  reproducibility with the real operators and the same seed; constructor checks. `AlgorithmQualityTest` compares GA (and
  SA) with Random Search on the Lift matrix over 30 seeded runs with budget 1000.
