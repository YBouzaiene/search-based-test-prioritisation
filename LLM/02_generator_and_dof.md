# 02 – TestOrderGenerator, Utils.degreesOfFreedom and their tests

Files: `src/.../encodings/TestOrderGenerator.java`, `src/.../utils/Utils.java` (only `degreesOfFreedom`),
`test/.../encodings/TestOrderGeneratorTest.java`, `test/.../utils/UtilsTest.java`

## Prompt

Continue with Step 2 (TestOrderGenerator + Utils.degreesOfFreedom + TestOrderGeneratorTest + UtilsTest) under the same
rules: hand-compile and hand-trace everything, no edits to pom.xml or "ready" files (Utils is partly ready: implement
only degreesOfFreedom and keep the rest untouched).

Extra care points: use only the injected Random in the generator (Fisher-Yates with nextInt(i + 1)); no new Random,
Math.random, ThreadLocalRandom, Collections.shuffle. Avoid jqwik APIs that may not exist in 1.10.2; prefer plain JUnit
loops with Mockito or Randomness.random().setSeed(...), restoring state in @AfterEach. In the mocked-Random test trace
the exact permutation by hand. Mark generated code with // LLM-generated.

Plan decisions: `testCases < 0` -> IllegalArgumentException, 0 allowed (empty order); null random/mutation ->
NullPointerException; `degreesOfFreedom(n) = n - 1`, n <= 0 returns 0, documented.

## Answer

- `TestOrderGenerator`: stores `random`, `mutation`, `testCases` (null checks via `Objects.requireNonNull`, negative
  count -> `IllegalArgumentException`). `get()` fills `0..n-1` and runs a Fisher-Yates shuffle:
  `for i = n-1 down to 1: j = random.nextInt(i + 1); swap(i, j)`; returns `new TestOrder(mutation, positions)`.
  No randomness is consumed for n <= 1.
- `Utils.degreesOfFreedom(n)`: `n <= 0 ? 0 : n - 1` (a `Math.max(0, n - 1)` would overflow for `Integer.MIN_VALUE`).
- `TestOrderGeneratorTest`: constructor checks; exact permutations with a mocked `Random` (hand-traced: draws 1,0,1 for
  n=4 give `[2,3,0,1]`; all-zero draws give `[1,2,3,0]`; draw `i` in each step gives the identity), n = 0/1 without
  randomness, shared mutation instance, fresh instances, validity for n = 0..60 with a seeded `Randomness`,
  reproducibility with equal seeds, all 6 permutations of 3 tests occur, every test occurs at every position.
  An `@AfterEach` re-seeds the global `Randomness` so no fixed seed leaks into other tests.
- `UtilsTest`: values for n = 2, 3, 4, 32, 100, 1, 0, negatives, `Integer.MAX_VALUE`, `Integer.MIN_VALUE`.
