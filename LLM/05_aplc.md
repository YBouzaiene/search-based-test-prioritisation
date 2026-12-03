# 05 – APLC fitness function and its tests

Files: `src/.../fitness_functions/APLC.java`, `test/.../fitness_functions/APLCTest.java`

## Prompt

Continue with Step 5 (APLC + APLCTest), same rules: hand-compile and hand-trace everything, no edits to pom.xml or
"ready" files, no jqwik APIs I am not sure about.

Spec (binding):
- APLC(T') = 1 - (sum TL_i)/(n*m) + 1/(2n), where TL_i is the 1-based position of the first test in the order that
  covers line i. Our encoding is 0-indexed, so add 1.
- Only lines covered by at least one test count (m = number of such lines). Uncovered lines are ignored.
- maximise = APLC, minimise = 1 - APLC. Result in [0,1].
- m = 0 (including n = 0): applyAsDouble and maximise return 0.0, minimise returns 1.0. Document in Javadoc.
- Constructor(boolean[][]): requireNonNull, reject non-rectangular matrices with IllegalArgumentException (use
  Utils.isRectangularMatrix, read its exact behaviour first), store a DEEP copy.
- applyAsDouble(TestOrder): NullPointerException on null; IllegalArgumentException if order.size() != number of tests (rows).
- maximise/minimise: NullPointerException on null, as declared in FitnessFunction.
- Performance: O(n*m) per evaluation at most; precompute the covering tests per covered line in the constructor; use
  long/double for n*m to avoid int overflow; avoid per-call allocations where easy.
- No clamping (it would only add equivalent mutants).
- Read FitnessFunction's Javadoc and APLC's existing skeleton first and follow any extra contract in them.

Tests (hand-computed values with trace): small matrix with two orders, best vs worst, swapped first positions,
maximise + minimise == 1, all-false column ignored, all-false / empty / zero-column matrix, single test, wrong order
size, null matrix / null order, ragged matrix, defensive copy, Lift matrix via Utils.parseCoverageMatrix.

## Answer

- `APLC(boolean[][])`: `requireNonNull` on the matrix and on every row (-> `NullPointerException`), then
  `Utils.isRectangularMatrix` (-> `IllegalArgumentException`), then a deep copy (rows cloned) and a precomputed
  `int[][] coveringTests` containing, for every covered line, the indices of the tests that cover it.
- `applyAsDouble(TestOrder)`: `NullPointerException` for null, `IllegalArgumentException` if
  `size() != number of tests` (checked before the m = 0 shortcut), `0.0` if no line is covered, otherwise builds
  `position[test]`, sums `min(position over covering tests) + 1` per covered line in a `long` and returns
  `1.0 - sum / (n * m) + 1.0 / (2.0 * n)` using doubles (no clamping needed: the 1-based sum keeps the value in (0,1)).
- `maximise` = `applyAsDouble`, `minimise` = `1.0 - applyAsDouble`.
- `APLCTest`: hand-computed values for a 3x4 matrix (with an uncovered column) and all six orders (traces in the test
  Javadocs: 0.5, 11/18, 13/18), a non-square 2x3 matrix (0.75 and 5/12), maximise/minimise, uncovered columns ignored
  (also in the middle), m = 0 cases (all-false, empty, zero columns), single test, argument checks, defensive copy,
  Lift matrix (values in [0,1], identity != reversed, repeatable), and a comparison with a naive reference
  implementation on 300 random matrices (seeded `Randomness`).

Note: the Lift test only asserts a range and an inequality, because the existing `Utils.parseCoverageMatrix` parses
the last cell of every comma-terminated row (`"true,"`) as `false`; the assertions hold with or without that quirk.
