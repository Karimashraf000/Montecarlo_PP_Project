# Code review checklist (used by every reviewer; M1 enforces it)

## Design (rubric C)
- [ ] Each class has exactly one responsibility (config / estimation / experimentation / entry point).
- [ ] No hard-coded N, task count, thread count or seed outside the runner's documented defaults.
- [ ] Estimators implement `PiEstimator`; the runner depends on the interface, not on concrete classes.
- [ ] Estimators never print; only `PiExperimentRunner` / `Main` produce output.
- [ ] No duplicated sampling code; both estimators follow `docs/CONTRACT.md` rule 3.
- [ ] Constants are named (no magic numbers); no unused code or commented-out blocks.
- [ ] Every public class and method has Javadoc; names follow Java conventions.

## Correctness (rubric A)
- [ ] Hit counters, loop indices and totals are `long`; the final division is in `double` (`4.0 * hits / n`).
- [ ] No integer division, no `Math.random()` in loops.
- [ ] Aggregation sums hit counts, never averages per-task estimates.
- [ ] Absolute error `|pi_est - Math.PI|` is reported wherever an estimate is reported.

## Concurrency (rubric B)
- [ ] Fixed-size pool; `Callable<Long>`; `Future<Long>`; no shared mutable counter; no shared `Random`.
- [ ] `ThreadLocalRandom.current()` is called inside the task, never in the submitting thread.
- [ ] `ExecutionException` and `InterruptedException` are handled (interrupt flag restored), not swallowed.
- [ ] The executor is shut down in `finally` (`shutdown`, `awaitTermination`, `shutdownNow` on failure).

## Benchmarking (rubric B / F)
- [ ] Warm-up runs are discarded; at least 5 timed runs per configuration; `System.nanoTime()`.
- [ ] No printing or file writing inside the timed region.
- [ ] Speedup is relative to the sequential baseline; results are exported with the frozen CSV schema.

## Build
- [ ] `./scripts/test.sh` passes; no compiler warnings (`-Xlint:all`).
