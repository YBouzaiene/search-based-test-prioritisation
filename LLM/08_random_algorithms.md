# 08 – RandomSearch, RandomWalk and their tests

Files: `src/.../algorithms/RandomSearch.java`, `src/.../algorithms/RandomWalk.java`,
`test/.../algorithms/AlgorithmTestSupport.java` (shared helpers), `test/.../algorithms/RandomSearchTest.java`,
`test/.../algorithms/RandomWalkTest.java`

## Prompt

Steps 7 and 8 together (this file: step 8, RandomSearch + RandomWalk). Same rules: hand-compile and hand-trace
everything, no edits to pom.xml or "ready" files, no jqwik, only the injected Random.

Spec:
- RandomSearch: notifySearchStarted(); loop while !searchMustStop(): generator.get(), evaluate with maximise,
  notifyFitnessEvaluation(), keep best (strict >). If budget is 0, return generator.get() unevaluated. Return the best.
- RandomWalk: notifySearchStarted(); current = generator.get(); if budget allows evaluate + notify and set best; then
  while !searchMustStop(): current = current.mutate() (always move), evaluate, notify, update best. Budget 0 returns the
  start unevaluated.
- All state local so findSolution is repeatable; requireNonNull on constructor args; getStoppingCondition returns the
  injected object. Exactly budget evaluations and exactly budget notifications.

Tests: counting fitness wrapper and real MaxFitnessEvaluations: budgets 0, 1, 2, 10, 100, best-of-sampled with a
scripted generator, repeated runs independent, seeded reproducibility.

## Answer

- `RandomSearch`: stores the three collaborators (`requireNonNull`); `findSolution` calls `notifySearchStarted()`,
  then while `!searchMustStop()` samples `encodingGenerator.get()`, evaluates it with `maximise`, calls
  `notifyFitnessEvaluation()` and keeps the candidate if its fitness is strictly higher; if nothing was sampled
  (budget 0) it returns one unevaluated `encodingGenerator.get()`. `getStoppingCondition()` returns the injected one.
- `RandomWalk`: same fields; `findSolution` calls `notifySearchStarted()`, takes `current = generator.get()`, returns it
  unevaluated if `searchMustStop()` already holds, otherwise evaluates and reports it (`best = current`) and then, while
  `!searchMustStop()`, always moves to `current.mutate()`, evaluates, reports and keeps strictly better ones.
- `AlgorithmTestSupport` (test helper, not a test): counting fitness function, counting stopping condition that wraps
  `MaxFitnessEvaluations`, scripted / counting generators and a scripted mutation recording its inputs and outputs.
- Tests: exactly `budget` evaluations and notifications for budgets 0, 1, 2, 10, 100 (one generated solution for budget
  0, exactly one starting point for the walk); budget 0 returns the unevaluated first solution / start; best of the
  scripted samples (budgets 1, 2, 3, 4, 6), ties keep the first, later worse samples do not replace the best; walk
  traces for budgets 1, 2, 4, 6 (always moves to the mutant, strict improvement, steps = budget - 1); repeated runs are
  independent (a worse later run does not return the previous best) and get the full budget; same seed gives the same
  result; getter and null checks.
