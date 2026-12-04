# Project 3 - Monte Carlo Estimation of pi with Executors & Futures

Estimates pi with a Monte Carlo simulation, first sequentially and then in parallel
(`ExecutorService` + `Callable<Long>` + `Future<Long>`), and compares runtime and accuracy.

Requirements: **JDK 17 or newer** (a JRE is not enough - `javac` must exist). No other libraries needed.
**New here? Read `docs/START_HERE.md` first.**

## Quick start

| Task | Linux / macOS | Windows |
|------|---------------|---------|
| Build | `bash scripts/build.sh` | `scripts\build.bat` |
| Run all tests | `bash scripts/test.sh` | `scripts\test.bat` |
| Run the program | `bash scripts/run.sh [options]` | `scripts\run.bat [options]` |
| Everything (build, test, experiment, plots) | `bash scripts/run_all.sh` | `scripts\run_all.bat` |

Running the scripts with `bash` avoids "Permission denied" (ZIP downloads often drop the executable bit).
The single entry point is `pi.Main` (`java -cp out/main pi.Main [options]`); it only delegates to `PiExperimentRunner`.
New test classes are found automatically: any public class in package `pi` whose name ends with `Test` and whose public
methods start with `test`.

## Project structure

```
src/main/java/pi/
  SimulationConfig.java      immutable parameters: N, tasks M, threads, optional seed        (M1)
  PiEstimator.java           interface: double estimatePi(SimulationConfig)                  (M1)
  SequentialPiEstimator.java single-threaded estimator                                       (M2)
  ParallelPiEstimator.java   ExecutorService + Callable<Long> + Future<Long>                 (M3)
  PiExperimentRunner.java    experiments, timing, CLI, CSV export                            (M4)
  ExperimentResult.java      one CSV row, frozen schema                                      (M1 + M4)
  Stats.java                 mean / median / std / min / max / speedup / efficiency          (M1 + M4)
  Main.java                  thin entry point                                                (M1)
src/test/java/pi/            dependency-free tests
scripts/                     build / test / run / run_all (.sh and .bat), team.py (ZIP helper), plot_results.py (M5)
docs/                        START_HERE, CONTRACT, ZIP_WORKFLOW, CODE_REVIEW_CHECKLIST, FRESH_COPY_CHECK, SUBMISSION_CHECKLIST, plan PDF
results/  plots/  report/  slides/
```

## Implementation status (the owner updates his row and tells M1)

| Component | Owner | Status |
|-----------|-------|--------|
| SimulationConfig, PiEstimator, Main, ExperimentResult, Stats | M1 | done |
| Config / splitting / stats / CSV tests, scripts, docs | M1 | done |
| `ParallelPiEstimator.splitPoints` (task-splitting rule) | M1 (contract) | done, tested - M3 keeps it |
| SequentialPiEstimator | M2 | **stub** |
| ParallelPiEstimator.estimatePi | M3 | **stub** |
| PiExperimentRunner (CLI, timing, CSV) | M4 | **stub** |
| plot_results.py, report | M5 | open |
| Slides, QA, mock oral | M6 | open |

## Rules everyone follows

Full text in `docs/CONTRACT.md`:

1. **Task splitting:** `base = N / M`, `rem = N % M`, task `i` gets `base + 1` points if `i < rem`; if `M > N`
   only `min(M, N)` tasks exist. Use `ParallelPiEstimator.splitPoints(n, m)`.
2. **Aggregation:** sum the `Future<Long>` hit counts into one `long`, then compute `4.0 * hits / N` once.
   Never average per-task estimates.
3. **RNG:** default `ThreadLocalRandom.current()` *inside* each task; repeatability mode (seed set) uses
   `new Random(seed)` (sequential) and `new Random(seed + taskIndex)` (parallel). Never share one `Random`.
4. Always shut the executor down in `finally`; never swallow `InterruptedException` / `ExecutionException`.
5. No hard-coded N, task or thread counts outside the runner's defaults; estimators never print.

## Teamwork

We work with ZIP files and one owner per file: `docs/ZIP_WORKFLOW.md`. Code review: `docs/CODE_REVIEW_CHECKLIST.md`.
