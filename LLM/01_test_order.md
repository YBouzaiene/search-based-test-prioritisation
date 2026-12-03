# 01 – TestOrder (encoding) and its tests

Files: `src/.../encodings/TestOrder.java` (constructor, `isValid`, `deepCopy`),
`test/.../encodings/TestOrderTest.java`, `test/.../encodings/TestOrderPropertiesTest.java`

## Prompt

Approved plan, step 1: implement `TestOrder` and write `TestOrderTest`.

Binding decisions from the plan (summarised from the conversation):
- `isValid`: O(n) check with a `seen` array; empty array is valid; `null` returns false (no exception); document in Javadoc.
- Constructor: `NullPointerException` for null mutation/positions, `IllegalArgumentException` for an invalid
  order, stores a defensive copy (`positions.clone()`).
- `deepCopy()`: new `TestOrder` with cloned array and the same mutation instance.
- Tests: no `new Random(...)` anywhere; use Mockito mocks. Boundary values (n-1 vs n, 0 vs -1, duplicates at first/last
  position), aliasing tests, jqwik properties in a separate `*Test` class.
- Keep Javadoc on every public method explaining edge cases.

## Answer

Summary of what was generated:

- `TestOrder(Mutation, int[])`: calls `super(mutation)` (which rejects a null mutation), `Objects.requireNonNull(positions)`,
  throws `IllegalArgumentException` if `!isValid(positions)`, then stores `positions.clone()`.
- `isValid(int[])`: returns false for `null`; allocates `boolean[] seen = new boolean[n]`; returns false for any entry
  `< 0`, `>= n` or already seen; otherwise true (so the empty array is valid).
- `deepCopy()`: `new TestOrder(getMutation(), positions)` (the constructor clones the array).
- `TestOrderTest`: table-style example tests for `isValid` (valid permutations, single element, empty, null, `n` out of
  range, negatives, duplicates, extreme ints), constructor (null arguments, invalid arrays, empty array, defensive copy,
  stored mutation), `deepCopy` (equal content, different identity, same mutation, independence), `size`, `self`.
- `TestOrderPropertiesTest` (jqwik): permutations are valid, a duplicated entry makes an order invalid, `deepCopy` keeps
  contents but not the array reference.
