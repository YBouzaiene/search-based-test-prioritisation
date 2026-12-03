# 07 – TournamentSelection and its tests

Files: `src/.../parent_selection/TournamentSelection.java`,
`test/.../parent_selection/TournamentSelectionTest.java`

## Prompt

Steps 7 and 8 together (this file: step 7, TournamentSelection). Same rules: hand-compile and hand-trace everything,
no edits to pom.xml or "ready" files, no jqwik, only the injected Random.

Spec (TournamentSelection):
- Constructors (int size, APLC, Random) and (APLC, Random) with default size 5. NullPointerException on null args;
  size < 1 throws IllegalArgumentException.
- selectParent(List): null population NPE; empty population IllegalArgumentException; k = min(size, population.size())
  (clamp, document it); draw k DISTINCT indices (partial Fisher-Yates over an index array, random.nextInt(remaining));
  return the participant with the highest maximise value; ties go to the earliest drawn (strict >). Never modify the
  population; return the population's own element.

Tests: scripted mocked Random for selection (show traces), ties, size 1, size = population, size > population, default
size 5, nulls / empty / invalid size.

## Answer

- Constructor: `requireNonNull` for the fitness function and the random, `IllegalArgumentException` for a size below 1;
  the two-argument constructor keeps delegating with the default size 5.
- `selectParent`: `requireNonNull(population)`, `IllegalArgumentException` for an empty list,
  `participants = min(tournamentSize, size)`; an index array `0..size-1`; for `i < participants`:
  `pick = i + random.nextInt(size - i)`, swap `indices[i]` and `indices[pick]`, evaluate
  `population.get(indices[i])` with `maximise` and keep it if `fitness > winnerFitness` (strict, so ties are won by the
  earliest drawn participant). The population is only read; the winner is the population's own element.
- Tests (traces in the Javadoc of each test, population P0..P4 with APLC 0.5, 0.611, 0.722, 0.611, 0.722):
  best participant wins (draws 0,0,0 -> P0,P1,P2 -> P2); tie (draws 4,3,0 -> P4,P0,P2 -> P4 wins the tie);
  distinct draws (3 of 3 participants, bounds 3,2,1); size 1; size = population size (bounds 5,4,3,2,1); size 10 clamped
  to the population size 3; default size 5 (bounds 8,7,6,5,4); population unchanged / own element; population of size 1;
  null constructor arguments; sizes 0, -1, `Integer.MIN_VALUE`; null and empty population; a seeded statistical test
  (size 2: the strictly worst individual never wins, the best ones do) and reproducibility with the same seed.
