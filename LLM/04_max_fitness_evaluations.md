# 04 – MaxFitnessEvaluations and its tests

Files: `src/.../stopping_conditions/MaxFitnessEvaluations.java`,
`test/.../stopping_conditions/MaxFitnessEvaluationsTest.java`

## Prompt

Continue with Step 4 (MaxFitnessEvaluations + MaxFitnessEvaluationsTest), same rules: hand-compile and hand-trace
everything, no edits to pom.xml or "ready" files, no jqwik APIs I am not sure about.

Spec reminders:
- Constructor(int max): max < 0 throws IllegalArgumentException; max == 0 is allowed.
- notifySearchStarted() resets the count to 0.
- notifyFitnessEvaluation() increments the count (saturate at max so it can never overflow).
- searchMustStop() returns count >= max.
- getProgress() returns 1.0 if max == 0, otherwise min(1.0, count / (double) max), always in [0,1], no division by zero.
- Document all edge cases in the Javadoc.

Tests (PIT-killing): for max = 1, 2 and 5 step through every count and assert both searchMustStop and getProgress at
count-1, count and count+1; max = 0 (stops immediately, progress 1.0); reset after exhaustion (not stopped, progress
0.0); extra notifications beyond the budget keep progress at 1.0; negative max throws (-1 and Integer.MIN_VALUE); fresh
instance progress 0.0 and not stopped for max > 0; progress exactly 0.5 at half budget; a large max such as
Integer.MAX_VALUE does not overflow. Show the hand trace for the boundary tests.

## Answer

- `MaxFitnessEvaluations(int)`: `IllegalArgumentException` for a negative budget, stores the budget, count = 0.
- `notifySearchStarted()`: count = 0.
- `notifyFitnessEvaluation()`: `if (count < max) count++` (saturating, so the count never exceeds the budget and
  can never overflow).
- `searchMustStop()`: `count >= max` (true from the start for a budget of 0).
- `getProgress()`: `1.0` if `max == 0`, else `count / (double) max`. Because of the saturation the value is always in
  [0, 1], so no extra `min` is needed.
- Tests: constructor (-1, `Integer.MIN_VALUE`, 0), stepping tests for max = 1, 2, 5 over counts 0..max+2 with explicit
  expected progress values (hand traces in the Javadoc of the tests), 99/100 vs 100/100, zero budget (also after
  notifications and restart), fresh instances for max in {1, 2, 5, 1000, `Integer.MAX_VALUE`}, reset after
  exhaustion and after partial use, reset on a fresh instance, saturation, exact fractions (0.25, 0.5, 0.75),
  `Integer.MAX_VALUE` budget, independent instances, use through the `StoppingCondition` interface.
