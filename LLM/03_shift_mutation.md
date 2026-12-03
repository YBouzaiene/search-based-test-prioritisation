# 03 – ShiftToBeginningMutation and its tests

Files: `src/.../mutations/ShiftToBeginningMutation.java` (`apply`),
`test/.../mutations/ShiftToBeginningMutationTest.java`

## Prompt

Continue with Step 3 (ShiftToBeginningMutation + ShiftToBeginningMutationTest), same rules: hand-compile and
hand-trace everything, no edits to pom.xml or "ready" files, only the injected Random, no jqwik APIs I am not sure about.

Spec reminders:
- n >= 2: idx = 1 + random.nextInt(n - 1); move element at idx to the front, shifting elements 0..idx-1 one position right.
- Return a NEW TestOrder with encoding.getMutation(); never modify the input.
- n <= 1: return an equal copy without touching the Random.
- Null input throws NullPointerException.
- Assignment example: [2,4,1,0,3] with chosen index 2 gives [1,2,4,0,3].

Tests: exact outputs with a mocked Random (hand trace for each), verify(random).nextInt(n - 1),
verifyNoInteractions(random) for n <= 1, idx = 1 and idx = n-1 boundaries, input unchanged, same mutation reference,
plus a seeded loop checking validity and that exactly one element moved to the front. Mark generated code with
// LLM-generated.

## Answer

- `apply(TestOrder)`: `Objects.requireNonNull(encoding)`; clones the backing array into `result`; if `n >= 2`:
  `index = 1 + random.nextInt(n - 1)`, `moved = source[index]`, `System.arraycopy(source, 0, result, 1, index)`,
  `result[0] = moved`; returns `new TestOrder(encoding.getMutation(), result)`. For `n <= 1` the clone is returned
  as a new object without using the `Random`.
- Tests (hand traces are in the Javadoc of each test): assignment example `[2,4,1,0,3]`, idx 2 -> `[1,2,4,0,3]`;
  lower boundary idx 1 (`[0,1,2,3]` -> `[1,0,2,3]`); upper boundary idx n-1 (`[2,0,3,1]` -> `[1,2,0,3]`); middle
  index (`[5,3,0,4,1,2]`, idx 4 -> `[1,5,3,0,4,2]`); n = 2 with `verify(random, times(2)).nextInt(1)`; unstubbed mock
  (idx 1); n = 0 and n = 1 with `verifyNoInteractions`; input unchanged and new instances; same mutation instance;
  null input; `Encoding.mutate()` delegation; seeded loop for n = 2..30 checking validity and the exact shift pattern;
  all indices 1..n-1 (and never 0) are chosen; same seed gives same mutations. An `@AfterEach` re-seeds the global
  `Randomness`.
