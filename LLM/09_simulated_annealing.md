# 09 – SimulatedAnnealing and its tests

Files: `src/.../algorithms/SimulatedAnnealing.java`, `test/.../algorithms/SimulatedAnnealingTest.java`,
`test/.../algorithms/AlgorithmTestSupport.java` (`CountingEnergy`), `test/.../algorithms/AlgorithmQualityTest.java`

## Prompt

Steps 9 and 10 together: SimulatedAnnealing + SimpleGeneticAlgorithm, each with tests. Same rules: hand-compile and
hand-trace, no edits to pom.xml or "ready" files, no jqwik, only the injected Random. Reuse AlgorithmTestSupport.

SimulatedAnnealing spec (binding, from the assignment):
- Minimisation with energy.minimise. Constants: WARMUP_STEPS = 100, P0 = 0.5, COOLING = 0.9, ACCEPT_FACTOR = 12,
  STAGNATION_STAGES = 3, MIN_TAU = 1e-9. Constructor requireNonNull; degreesOfFreedom < 0 throws
  IllegalArgumentException; nAccept = 12 * max(1, degreesOfFreedom).
- findSolution: notifySearchStarted(). Warm-up (NOT reported to the stopping condition): c = generator.get();
  E_c = minimise(c); random walk of 100 steps from c (w = w.mutate()), meanDE = average |E_i - E_(i-1)| starting from
  E_c; tau = -meanDE / ln(0.5); if meanDE == 0 or tau < MIN_TAU use MIN_TAU. c itself (not the walk's end) is the
  starting point; do not re-evaluate it.
- Main loop: current = c, best = c. While !searchMustStop() and stagnantStages < 3: stage with accepted = 0,
  stageStartBest = bestE; inner loop while accepted < nAccept and !searchMustStop(): mutant = current.mutate();
  E = minimise(mutant); notifyFitnessEvaluation(); dE = E - currentE; accept if dE <= 0, else accept if
  random.nextDouble() < exp(-dE / tau) (draw nextDouble only for worse mutants); on accept update current and
  accepted++; update best if E < bestE. After the stage tau *= 0.9; if bestE < stageStartBest stagnantStages = 0 else
  stagnantStages++.
- Return the best ever seen. Valid result for budgets 0, 1, 2 and degreesOfFreedom 0.

Tests (SA part): counting energy and real MaxFitnessEvaluations; reported evaluations <= budget; fitness calls ==
notified + 101 for the warm-up; constant energy does not give NaN or hang; equal energy is always accepted;
verify(random, never()).nextDouble() for better/equal mutants; nextDouble 0.0 accepts and 0.999999 rejects a worse
mutant; stagnation stop with a scripted sequence; elitism; repeated runs independent. Quality on the Lift matrix
(Utils.parseCoverageMatrix): over 30 seeded runs with budget 1000, SA mean >= RS mean. Keep every test fast.

## Answer

- `SimulatedAnnealing`: constants as specified; constructor with `requireNonNull` and the
  `IllegalArgumentException` for negative degrees of freedom, `acceptancesPerStage = 12 * max(1, dof)`.
  `findSolution` follows the specification literally: warm-up with unreported `minimise` calls (start + 100 walk steps),
  `tau = -meanDE / ln(0.5)` floored to `1e-9` if `meanDE == 0` or too small, the main loop with stages, acceptance
  (`dE <= 0 || nextDouble() < exp(-dE / tau)`, so `nextDouble` is only drawn for worse mutants), best update with strict
  `<`, geometric cooling and the stagnation counter, and returns the best solution ever seen.
- Tests (hand traces in the test Javadocs): exactly `budget` reported and `budget + 101` energy evaluations for budgets
  0, 1, 2, 10, 50, 100; only `minimise` is used; constant energy stops after `3 * 12 * max(1, dof)` evaluations
  (36, 36, 72, 108 for dof 0..3) without any random draw; a scripted warm-up with `meanDE = 1`, hence
  `tau = 1/ln 2` and an acceptance probability of exactly 0.25 for `dE = 2` (draws 0.0 / 0.24 accept, 0.26 / 0.999999
  reject, and the next step starts from the mutant or from c accordingly); better and equal mutants are accepted
  without a draw; an improvement in the second stage resets the stagnation counter (60 evaluations instead of 36);
  the returned energy is the minimum over the start and all reported evaluations; independent repeated runs; same seed
  gives the same result; constructor checks. `AlgorithmQualityTest` compares the mean APLC of SA (and GA) with Random
  Search on the Lift matrix over 30 seeded runs with budget 1000.
