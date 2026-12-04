# Integration contract (change only with the agreement of ALL owners)

## 1. Monte Carlo rule (identical in both estimators)

Recommended variant (matches the assignment wording "inscribed circle"):

* sample `x, y` uniformly in `[-1, 1)` : `rnd.nextDouble(-1.0, 1.0)`
* hit if `x*x + y*y <= 1.0`
* `pi_est = 4.0 * hits / totalPoints`, `absError = Math.abs(pi_est - Math.PI)`

Equivalent alternative: unit quarter-circle in `[0, 1) x [0, 1)` with the same hit test and formula.
**Team default (proposed by M1): `[-1,1)^2`** - use it in both estimators and say so in the report. Change it only if everyone agrees in the group chat.

Expected statistical error: sigma(pi_est) = 4 * sqrt(p(1-p)/N) with p = pi/4, i.e. about **1.64 / sqrt(N)**
(N=1e5: 0.0052, N=1e6: 0.0016, N=1e7: 0.0005). Agreement tests use a tolerance of `5 * 1.64 / sqrt(N)`.

## 2. Three rules

### Rule 1 - Task splitting (long arithmetic)
```
base = N / M
rem  = N % M
task i gets base + 1 points if i < rem, otherwise base
```
Sizes sum to N exactly and differ by at most 1. If `M > N`, only the first `N` tasks exist (1 point each);
zero-point tasks are never submitted. Implemented and tested as `ParallelPiEstimator.splitPoints(n, m)`;
`SimulationConfig.effectiveTasks()` returns `min(M, N)`.

### Rule 2 - Safe aggregation
Each `Callable<Long>` returns its local hit count. The main thread sums all `Future<Long>` results into one
`long totalHits` and computes `4.0 * totalHits / totalPoints` once. Never average per-task pi estimates.

### Rule 3 - RNG and concurrency
* Default (`seed == null`): `ThreadLocalRandom.current()` called **inside** each task (sequential: once before the loop).
* Repeatability mode (`seed != null`): sequential `new Random(seed)`; parallel per-task `new Random(seed + taskIndex)`,
  with N and M held fixed (changing M changes task boundaries and seeds) -> bit-for-bit identical estimates.
* Never share one mutable `Random` or a global hit counter between threads.
* Always shut the executor down in `finally`; never swallow `InterruptedException` or `ExecutionException`.

## 3. Classes and owners

| Class | Responsibility | Owner |
|-------|----------------|-------|
| `SimulationConfig` | immutable N, M, threads, optional seed; validation; `effectiveTasks()` | M1 |
| `PiEstimator` | `double estimatePi(SimulationConfig)`, default `name()` | M1 |
| `SequentialPiEstimator` | sequential simulation | M2 |
| `ParallelPiEstimator` | Executor + Callable + Future; uses `splitPoints` | M3 |
| `PiExperimentRunner` | CLI, warm-up, repeated runs, speedup, console table, CSV | M4 |
| `ExperimentResult`, `Stats` | CSV row (frozen schema), statistics helpers | M1 + M4 |
| `Main` | thin entry point, no logic | M1 |

Validation of `SimulationConfig`: `totalPoints > 0`, `numTasks >= 1`, `numThreads >= 1`, otherwise
`IllegalArgumentException`. `numTasks > totalPoints` is allowed (clamped). Warm-up and repetition counts are **not**
part of the config; they belong to the runner.

## 4. Frozen CSV schema (one row per measured run)

```
mode,N,numTasks,numThreads,cpuCores,runIndex,piEstimate,absError,timeMs,speedup,efficiency
```
`mode` is `sequential` or `parallel`. `speedup`/`efficiency` are empty for sequential rows. Decimal separator is
always a dot. Implemented as `ExperimentResult.CSV_HEADER` / `toCsvRow()`. Machine information (CPU model, cores,
RAM, OS, Java version, date) goes to `results/machine_info.txt`.

## 5. Team standards (proposed defaults - reply in the group chat if you disagree, otherwise they stand)

| Decision | Default |
|----------|---------|
| Java version / build tool | JDK 17 or newer / plain javac scripts in `scripts/` |
| Sampling variant | square [-1,1)^2, hit if x*x + y*y <= 1.0 |
| Plotting tool | Python 3 + matplotlib + pandas (Excel is manual and breaks the "automated" bonus criterion) |
| Machine for final measurements | the strongest laptop in the team (decided by M4), plugged in, idle |
| Plot budget | 2-3 core plots in the report, the rest in the slides |
| Workflow | ZIP files, one owner per file - see `docs/ZIP_WORKFLOW.md` |
