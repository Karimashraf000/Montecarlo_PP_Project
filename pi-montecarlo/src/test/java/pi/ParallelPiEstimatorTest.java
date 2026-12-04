package pi;

import static pi.Assertions.assertEquals;
import static pi.Assertions.assertThrows;
import static pi.Assertions.assertTrue;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tests the parallel Monte Carlo Pi estimator.
 */
public class ParallelPiEstimatorTest {

    private static final String POOL_THREAD_PREFIX = "pool-";
    private static final int REPEATED_ESTIMATES = 100;
    private final ParallelPiEstimator estimator = new ParallelPiEstimator();

    /** Checks that the estimated value is close to Pi. */
    public void testEstimateIsCloseToPi() {
        long n = 1_000_000L;
        double estimate = estimator.estimatePi(SimulationConfig.of(n, 16, 4));
        assertEquals(Math.PI, estimate, ErrorUtil.tolerance(n), "estimate close to Pi");
    }

    /** Checks that the estimator works with one thread. */
    public void testSingleThreadWorks() {
        long n = 1_000_000L;
        double estimate = estimator.estimatePi(SimulationConfig.of(n, 1, 1));

        assertEquals(Math.PI, estimate, ErrorUtil.tolerance(n), "one thread");
    }

    /** Checks that more tasks than threads work correctly. */
    public void testMoreTasksThanThreadsWorks() {
        long n = 1_000_000L;
        double estimate = estimator.estimatePi(SimulationConfig.of(n, 64, 2));

        assertEquals(Math.PI, estimate, ErrorUtil.tolerance(n), "64 tasks, 2 threads");
    }

    /** Checks that more tasks than points do not cause invalid results. */
    public void testMoreTasksThanPointsWorks() {
        double estimate = estimator.estimatePi(SimulationConfig.of(7, 20, 4));

        assertTrue(estimate >= 0.0 && estimate <= 4.0, "estimate must be in [0, 4]");

        double hits = estimate * 7 / 4.0;
        assertTrue(Math.abs(hits - Math.rint(hits)) < 1e-9, "hit count must be an integer");
    }

    /** Checks the result when only one point is simulated. */
    public void testSinglePointWorks() {
        double estimate = estimator.estimatePi(SimulationConfig.of(1, 8, 4));

        assertTrue(estimate == 0.0 || estimate == 4.0, "one point gives 0 or 4");
    }

    /** Checks reproducibility when the same seed is used. */
    public void testSameSeedGivesIdenticalResults() {
        SimulationConfig config = SimulationConfig.of(1_000_000L, 8, 4).withSeed(42L);

        assertEquals(
                estimator.estimatePi(config),
                estimator.estimatePi(config),
                0.0,
                "same seed must give same result"
        );
    }

    /** Checks that seeded results are independent of thread count. */
    public void testSeededResultIsIndependentOfThreadCount() {
        SimulationConfig first = SimulationConfig.of(1_000_000L, 8, 2).withSeed(7L);
        SimulationConfig second = SimulationConfig.of(1_000_000L, 8, 4).withSeed(7L);

        assertEquals(
                estimator.estimatePi(first),
                estimator.estimatePi(second),
                0.0,
                "result must not depend on thread count"
        );
    }

    /** Checks that hit counts are summed using long arithmetic. */
    public void testHitCountsAreSummedInLongArithmetic() {
        List<Callable<Long>> tasks = List.of(
                () -> (long) Integer.MAX_VALUE,
                () -> (long) Integer.MAX_VALUE,
                () -> (long) Integer.MAX_VALUE
        );
        long total = ParallelPiEstimator.sumHits(
                Executors.newFixedThreadPool(2), tasks
        );
        assertEquals(3L * Integer.MAX_VALUE, total, "long aggregation");
    }

    /** Checks that task failures are propagated and the pool is shut down. */
    public void testFailingTaskIsPropagatedAndPoolIsShutDown() {
        List<Callable<Long>> tasks = List.of(
                () -> 5L,
                () -> { throw new IllegalArgumentException("boom"); },
                () -> 7L
        );
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            ParallelPiEstimator.sumHits(pool, tasks);
            throw new AssertionError("task failure must be propagated");
        } catch (IllegalStateException e) {
            assertTrue(e.getCause() instanceof IllegalArgumentException, "original cause");
            assertEquals("boom", e.getCause().getMessage(), "original message");
        }

        assertTrue(pool.isShutdown(), "pool must be shut down");
    }

    /** Checks that the pool is shut down after successful execution. */
    public void testPoolIsShutDownAfterSuccess() {
        List<Callable<Long>> tasks = List.of(() -> 1L, () -> 2L);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        assertEquals(3L, ParallelPiEstimator.sumHits(pool, tasks), "sum of results");
        assertTrue(pool.isShutdown(), "pool must be shut down");
    }

    /** Checks that null configurations are rejected. */
    public void testNullConfigIsRejected() {
        assertThrows(
                NullPointerException.class,
                () -> estimator.estimatePi(null),
                "null config"
        );
    }
    /** Checks important workload splitting cases. */
    public void testSplitPointsEdgeCases() {
        assertTrue(
                java.util.Arrays.equals(
                        new long[]{4, 3, 3},
                        ParallelPiEstimator.splitPoints(10, 3)
                ),
                "10 points across 3 tasks"
        );
        assertTrue(
                java.util.Arrays.equals(
                        new long[]{1, 1, 1},
                        ParallelPiEstimator.splitPoints(3, 10)
                ),
                "more tasks than points"
        );
    }
    /** Checks that repeated estimates do not leave pool threads alive. */
    public void testRepeatedEstimatesLeaveNoPoolThreads() throws InterruptedException {
        for (int i = 0; i < REPEATED_ESTIMATES; i++) {
            estimator.estimatePi(SimulationConfig.of(10_000L, 8, 4));
        }
        Thread.sleep(200);
        long aliveThreads = Thread.getAllStackTraces().keySet().stream()
                .filter(Thread::isAlive)
                .filter(t -> t.getName().startsWith(POOL_THREAD_PREFIX))
                .count();
        assertEquals(0L, aliveThreads, "no pool threads should remain alive");
    }
}
