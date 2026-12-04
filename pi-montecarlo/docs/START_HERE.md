# START HERE - first steps for every member

1. Unzip this project into a folder **with no spaces in the path** (for example `C:\pi-montecarlo`).
2. Install a **JDK 17 or newer** (not only a JRE). Check with `javac -version`.
3. Run `scripts\test.bat` (Linux/macOS: `bash scripts/test.sh`). You should see `Tests passed: ... failed: 0`.
4. Read `docs/CONTRACT.md` (10 minutes) - it is the one thing everybody codes against.
5. Read your own section below and the detailed task sheet of your member number in `docs/Team_Task_Division_Plan.pdf`
   (the PDF mentions Git in a few places - use `docs/ZIP_WORKFLOW.md` instead).
6. Work only on **your files**. Send them back with `python scripts/team.py pack Mx vN`.

Sampling rule, splitting, aggregation and RNG rules are fixed in `docs/CONTRACT.md`. Do not change class names or
method signatures without telling everyone.

---

## M1 - Architect & Integrator
Files: `SimulationConfig`, `PiEstimator`, `Main`, `ExperimentResult`, `Stats`, tests for them, `scripts/`, `docs/`, README.
Status: **done (master_v1)**. Still to do: merge ZIPs, review M3's code EARLY, code-quality gate, fresh-copy check, final package.

## M2 - Sequential Estimator & Correctness
Files: `src/main/java/pi/SequentialPiEstimator.java`, new `ErrorUtil.java`, new tests `SequentialPiEstimatorTest`, `ErrorUtilTest`, `AgreementTest` (with M3).
First steps:
1. Implement `estimatePi`: `long` loop and hit counter, sample per `CONTRACT.md`, `4.0 * hits / totalPoints`; with a seed use `new Random(seed)`, otherwise one `ThreadLocalRandom.current()` before the loop.
2. Create `ErrorUtil` (`absoluteError(est)`, `expectedSigma(n)` = 1.64 / sqrt(n)); tell M3 and M4 when it is ready.
3. Tests: within 5 sigma of pi for N = 1e5, 1e6, 1e7; seeded runs identical; error shrinks with N.
Send first version early - M4 needs it to start benchmarking.

## M3 - Parallel Estimator (critical path)
Files: `src/main/java/pi/ParallelPiEstimator.java`, new tests `ParallelPiEstimatorTest`, `AgreementTest` (with M2).
First steps:
1. Keep `splitPoints(long n, int m)` exactly as it is (M1's tests depend on it) and USE it.
2. Implement `estimatePi`: fixed pool of `numThreads`, one `Callable<Long>` per task (hit count as local `long`), `List<Future<Long>>`, sum into one `long`, `4.0 * totalHits / N`.
3. `ThreadLocalRandom.current()` inside `call()` (default); `new Random(seed + taskIndex)` only when a seed is set.
4. Handle `ExecutionException` / `InterruptedException`; shut the pool down in `finally`.
Ask M1 for an early review as soon as the first draft compiles. M4's final benchmark waits for you.

## M4 - Experiment Runner & Benchmarking
Files: `src/main/java/pi/PiExperimentRunner.java`, `scripts/run_all.sh|bat`, `results/`, optional test.
First steps (Day 1):
1. Create a small mock `results/results.csv` using the frozen header (`ExperimentResult.CSV_HEADER`) and send it to M5 so plotting can start now.
2. Write the CLI (`--points --threads --runs --warmup --csv --help`), warm-up + repeated timing with `System.nanoTime()`, use `ExperimentResult` and `Stats`.
3. Until M3 is ready, test your pipeline with the sequential estimator only.
Use `ExperimentResult.toCsvRow()` for every row; write `results/machine_info.txt` (CPU, cores, RAM, OS, Java version).

## M5 - Data Analysis, Plots & Report
Files: `scripts/plot_results.py`, `plots/`, `report/`.
First steps:
1. Wait for M4's mock `results.csv` (or create your own with the same header) and write `plot_results.py` against it: convergence (pi vs N with 1/sqrt(N) envelope), log-log error vs N, runtime and speedup vs threads.
2. Draft the report (about 3 pages): method and variance, design, setup, results, interpretation. Use real data only - never adjust numbers.
3. Collect short paragraphs from M1 (class design), M2 (correctness), M3 (RNG), M4 (timing method).

## M6 - QA, Presentation & Oral Coach
Files: `slides/`, `docs/QA_LOG.md`, `docs/RUBRIC_CHECKLIST.md`, new `EdgeCaseTest.java`.
First steps:
1. Create `docs/RUBRIC_CHECKLIST.md` from section 13 of the PDF.
2. Draft the slide skeleton (7-8 slides, one speaker each) and the quiz-prep notes from section 12 of the PDF.
3. When M2/M3 code exists: write edge-case tests (M > N, N not divisible by M, 1 thread, failing task) and break the CLI with bad input.
4. Organise the first mock oral round BEFORE the code freeze.
