# 11 – Risk checks for hidden tests

File: `test/.../algorithms/HiddenTestRiskTest.java` (new test class only; no source file and no pom.xml changed)

## Prompt

Everything passes on Artemis (all 20 public tests, line 100%, branch 99.32%, mutation 98.98). Now I want a RISK CHECK
for the hidden tests. Do NOT change any file in src/ and do NOT touch pom.xml. You may only ADD a new test class:
test/.../algorithms/HiddenTestRiskTest.java (and LLM/11_risk_checks.md). Same rules: hand-trace, no new Random, only
Randomness.random().setSeed(...) and restore state in @AfterEach.

Write fast tests (each well under 5 seconds; whole class under 30 seconds total) that check:
1. Edge budgets through AlgorithmBuilder-built algorithms on Lift: budgets 0, 1, 2, 3 for RS, RW, SA, GA all return a
   valid TestOrder (TestOrder.isValid) and never throw, and never exceed the budget in reported evaluations.
2. Repeatability: calling findSolution() 3 times on the same instance gives valid results each time, each with a full
   fresh budget.
3. Tiny problems: a matrix with 1 test, 2 tests, and 3 tests (hand-made) for all four algorithms, valid result, no
   exception, no infinite loop.
4. A matrix with an all-false column and a matrix that is entirely false, for all four algorithms: no NaN, no
   exception, valid result.
5. A larger synthetic instance (100 tests x 300 lines), built deterministically from Randomness.random() with a fixed
   seed: each covered line is covered by a random subset of 1-10 tests. With budget 1000 and 10 seeded runs, report the
   mean APLC of RS, RW, SA and GA. Assert only loose sanity (GA mean >= RS mean, all values in [0,1]); print the four
   means to stdout.
6. A timing check: one run of each algorithm on a 200 x 1000 synthetic matrix with budget 1000 must finish in under
   10 seconds each.

After writing, give a summary and the printed expectations. Flag tests that could be flaky. Do not change src.

## Answer

`HiddenTestRiskTest` contains six tests, one per requested check:
- edge budgets 0..3 for all four algorithms, once built by `AlgorithmBuilder` (validity) and once wired like the builder
  but with a counting stopping condition (reported evaluations never exceed the budget; exact for RS, RW and GA);
- three consecutive runs on one instance, builder-built (valid, progress back at 1.0 after every run) and counted
  (exactly 50 reported evaluations per run, one `notifySearchStarted` per run);
- tiny hand-made matrices with 1, 2 and 3 tests under `assertTimeoutPreemptively`;
- matrices with uncovered columns and entirely false matrices (no NaN, `maximise + minimise == 1`);
- a deterministic synthetic 100 x 300 instance (seeded through `Randomness`), 10 seeded runs per algorithm, printing the
  four means and asserting only the range [0,1] and GA mean >= RS mean;
- a timing check of one run per algorithm on a synthetic 200 x 1000 matrix (limit 10 s, elapsed time printed).
