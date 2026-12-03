# 06 – OrderCrossover and its tests

Files: `src/.../crossover/OrderCrossover.java` (`apply`), `test/.../crossover/OrderCrossoverTest.java`

## Prompt

Continue with Step 6 (OrderCrossover + OrderCrossoverTest), same rules: hand-compile and hand-trace everything, no
edits to pom.xml or "ready" files, no jqwik, only the injected Random.

Spec (binding):
- Draw a = random.nextInt(n), then b = random.nextInt(n), in this call order. lo = min(a,b), hi = max(a,b).
- child[lo..hi] (inclusive) = parent1[lo..hi]. Then fill the remaining slots with the missing genes in the order they
  appear in parent2, scanning parent2 from index 0 and filling the child's free slots from index 0 upwards.
- Assignment example: [1,2,3,0,4] x [3,0,2,1,4] with indices 2 and 3 gives [2,1,3,0,4]. Show this trace.
- Return a NEW TestOrder with parent1.getMutation(); never modify the parents.
- Null parent: NullPointerException. Size mismatch: IllegalArgumentException. n = 0: return an empty copy without
  touching the Random. n = 1: normal path.
- Read the OrderCrossover skeleton Javadoc first and follow any extra contract in it.

Tests (hand trace for each): the assignment example with mocked nextInt thenReturn(2, 3); reversed (3, 2); equal
indices (2, 2); full range (0, n-1); single-gene sections at index 0 and n-1; verify number and argument of nextInt(n)
calls; parents unchanged; identical parents; n = 0 and n = 1; size mismatch and nulls; a seeded loop checking the child
is a valid permutation and child[lo..hi] equals parent1[lo..hi]; same mutation reference.

## Answer

- `apply(parent1, parent2)`: `requireNonNull` on both parents, `IllegalArgumentException` if the sizes differ, empty
  copy (with the mutation of parent1, no randomness used) for n = 0. Otherwise `first = nextInt(n)`,
  `second = nextInt(n)`, `low = min`, `high = max`; copies `parent1[low..high]` to the same positions of the child and
  marks those genes; then scans parent2 from index 0 and puts every unmarked gene into the next free child slot
  (`next` starts at 0 and jumps from `low` to `high + 1`). Returns `new TestOrder(parent1.getMutation(), child)`.
- `OrderCrossoverTest`: assignment example (trace in the test Javadoc: `[2,1,3,0,4]`), reversed indices, equal
  indices (`[0,2,3,1,4]`), full range, sections at the beginning / end / middle on identity x reversed parents
  (`[0,4,3,2,1]`, `[3,2,1,0,4]`, `[0,1,2,4,3]`, `[1,0,2,3,4]`, `[5,1,2,3,4,0]`), identical parents for every section,
  n = 0 and n = 1, number and bound of `nextInt` calls, parents unchanged, mutation of the first parent, size mismatch
  and null parents, and a seeded loop (n = 1..30) using a recording mock that delegates to `Randomness` so that the
  drawn section is known: the child is valid, contains `parent1[lo..hi]` at the same positions and the remaining genes
  in the order of parent2.
