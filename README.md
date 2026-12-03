# Search-Based Test Case Prioritisation

Java 25 / Maven implementation of meta-heuristic search for regression test case prioritisation
(University of Passau, Search-Based Software Engineering).

## Implemented
- Encoding: `TestOrder` (permutation) with validity check and `TestOrderGenerator`
- Operators: `ShiftToBeginningMutation`, `OrderCrossover`, `TournamentSelection`
- Fitness: APLC (Average Percentage of Line Coverage), maximise and minimise variants
- Stopping condition: `MaxFitnessEvaluations`
- Algorithms: Random Search, Random Walk, Simulated Annealing, Simple Genetic Algorithm

## Build and run
```bash
mvn package
java -jar target/Test_Prioritisation.jar -c Lift RS RW SA GA
```

## Testing
Unit tests under `test/` (JUnit, Mockito); mutation testing with PIT:
`mvn clean test pitest:mutationCoverage`.

## Notes
Academic coursework. LLM usage is documented in `LLM/`.
