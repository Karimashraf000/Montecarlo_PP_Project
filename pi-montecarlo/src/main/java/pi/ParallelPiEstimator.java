
package pi;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.random.RandomGenerator;

/**
 * Estimates Pi using parallel Monte Carlo simulation.
 */
public final class ParallelPiEstimator implements PiEstimator {

    private static final double AREA_RATIO_FACTOR = 4.0;
    private static final double LOWER_BOUND = -1.0;
    private static final double UPPER_BOUND = 1.0;
    private static final double RADIUS_SQUARED = 1.0;
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 30;

    /**
     * Estimates Pi using multiple parallel tasks.
     *
     * @param config simulation configuration
     * @return estimated value of Pi
     * @throws NullPointerException if config is null
     * @throws IllegalStateException if a task fails or execution is interrupted
     */
    @Override
    public double estimatePi(SimulationConfig config) {

        Objects.requireNonNull(config, "config");

        long totalPoints = config.getTotalPoints();
        long[] sizes = splitPoints(totalPoints, config.getNumTasks());

        List<Callable<Long>> tasks = new ArrayList<>(sizes.length);

        for (int i = 0; i < sizes.length; i++) {
            tasks.add(new HitCountTask(sizes[i], i, config.getSeed()));
        }

        ExecutorService pool = Executors.newFixedThreadPool(config.getNumThreads());
        long totalHits = sumHits(pool, tasks);

        return AREA_RATIO_FACTOR * totalHits / totalPoints;
    }

    /**
     * Submits all tasks, collects their results, and safely aggregates
     * the total number of points that fall inside the circle.
     *
     * @param pool executor service used to execute tasks
     * @param tasks list of tasks to execute
     * @return total number of successful hits
     * @throws IllegalStateException if a task fails or execution is interrupted
     */
    static long sumHits( ExecutorService pool , List<Callable<Long>> tasks) {

        List<Future<Long>> futures = new ArrayList<>(tasks.size());
        try {
            // Submit all tasks to the thread pool
            for (Callable<Long> task : tasks) {
                futures.add(pool.submit(task));
            }
            // Collect and aggregate task results
            long totalHits = 0;

            for (Future<Long> future : futures) {
                totalHits += future.get();
            }

            return totalHits;

        } catch (ExecutionException e) {
            // Cancel all submitted tasks after a failure
            cancelAll(futures);

            Throwable cause = e.getCause() != null ? e.getCause() : e;
            throw new IllegalStateException(
                    "A Monte Carlo task failed: " + cause + " - " , cause);
        } catch (InterruptedException e) {
            // Cancel all submitted tasks
            cancelAll(futures);
            // Restore the interrupted status
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "The estimation was interrupted",
                    e
            );

        } finally {

            // Always shut down the thread pool
            shutdownPool(pool);
        }
    }

    /**
     * Cancels all submitted tasks.
     *
     * @param futures list of futures to cancel
     */
    private static void cancelAll(List<Future<Long>> futures) {

        for (Future<Long> future : futures) {
            future.cancel(true);
        }
    }

    /**
     * Shuts down the executor service and waits for its termination.
     * Forces shutdown if the pool does not terminate within the timeout.
     *
     * @param pool executor service to shut down
     */
    private static void shutdownPool(ExecutorService pool) {

        pool.shutdown();

        try {
            if (!pool.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
            
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }


    /**
     * Splits the total number of points evenly among the requested tasks.
     * The first tasks receive one extra point when a remainder exists.
     * The effective number of tasks never exceeds the total number of points.
     *
     * @param n total number of points
     * @param m requested number of tasks
     * @return array containing the number of points assigned to each task
     * @throws IllegalArgumentException if n is not positive or m is less than one
     */
    static long[] splitPoints(long n, int m) {

        if (n <= 0) {
            throw new IllegalArgumentException(
                    "n must be > 0 but was " + n
            );
        }

        if (m < 1) {
            throw new IllegalArgumentException(
                    "m must be >= 1 but was " + m
            );
        }

        long base = n / m;
        long rem = n % m;

        int tasks = (int) Math.min((long) m, n);

        long[] sizes = new long[tasks];

        for (int i = 0; i < tasks; i++) {
            sizes[i] = base + (i < rem ? 1 : 0);
        }

        return sizes;
    }

    /**
     * A task that generates random points and counts how many
     * fall inside the unit circle.
     */
    private static final class HitCountTask implements Callable<Long> {

        private final long points;
        private final int taskIndex;
        private final Long seed;

        /**
         * Creates a task with its assigned workload and random seed.
         *
         * @param points number of points to simulate
         * @param taskIndex unique index of this task
         * @param seed optional seed for reproducible random generation
         */
        private HitCountTask(long points, int taskIndex, Long seed) {
            this.points = points;
            this.taskIndex = taskIndex;
            this.seed = seed;
        }

        /**
         * Executes the Monte Carlo simulation for this task.
         *
         * @return number of points that fall inside the unit circle
         * @throws IllegalStateException if the task is interrupted
         */
        @Override
        public Long call() {

            RandomGenerator random = seed == null
                    ? ThreadLocalRandom.current()
                    : new Random(seed + taskIndex);

            long hits = 0;

            for (long i = 0; i < points; i++) {

                // Check whether this task has been interrupted
                if (Thread.currentThread().isInterrupted()) {
                    throw new IllegalStateException(
                            "Task " + taskIndex + " was cancelled"
                    );
                }

                // Generate random coordinates
                double x = random.nextDouble(LOWER_BOUND, UPPER_BOUND);
                double y = random.nextDouble(LOWER_BOUND, UPPER_BOUND);

                // Check whether the point is inside the unit circle
                if (x * x + y * y <= RADIUS_SQUARED) {
                    hits++;
                }
            }

            return hits;
        }
    }
}
