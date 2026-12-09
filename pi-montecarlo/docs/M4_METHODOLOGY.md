# Methodology paragraph (M4 -> M5, for the report)

Each configuration (N, number of threads) was run 3 times as a warm-up whose results are discarded, so that the JIT
compiler has already optimised the sampling loop, and then measured 7 times. Time was taken with `System.nanoTime()`
(a monotonic clock, unlike `currentTimeMillis()`), around exactly one call of `estimatePi`, and converted to ms. For the
parallel version this includes creating and shutting down the thread pool and submitting the tasks, because that is part
of the real cost of parallelising. Nothing is printed inside the timed region. We report mean, median, standard
deviation, minimum and maximum of all runs and keep outliers. The sequential estimator is the baseline:
speedup = median(T_sequential) / T_parallel, efficiency = speedup / threads, and numTasks = 4 x threads. No seed was used
in the benchmarks (ThreadLocalRandom); seeded mode is only for the repeatability test. All final measurements were taken
on one machine (see results/machine_info.txt), plugged in, with other programs closed.

# Changelog line (for M1)
M4: PiExperimentRunner implemented (CLI, warm-up, nanoTime runs, speedup/efficiency, results_runs/summary/convergence/numtasks CSV, machine_info.txt); run_all.sh/.bat finalized.
