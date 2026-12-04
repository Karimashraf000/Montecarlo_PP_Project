package pi;

import java.util.Objects;

/**
 * Immutable parameters of one Monte Carlo run.
 *
 * <p>A configuration says <em>how many</em> random points to simulate, <em>how many</em> tasks to split
 * them into, <em>how many</em> threads the pool may use, and (optionally) a seed that switches the
 * estimators into repeatability mode. It deliberately knows nothing about benchmarking (warm-up
 * runs, number of repetitions): those belong to {@link PiExperimentRunner}.</p>
 *
 * <p>Validation rules (violations throw {@link IllegalArgumentException}):</p>
 * <ul>
 *   <li>{@code totalPoints > 0}</li>
 *   <li>{@code numTasks >= 1}</li>
 *   <li>{@code numThreads >= 1}</li>
 * </ul>
 * <p>{@code numTasks > totalPoints} is <strong>allowed</strong>; the parallel estimator clamps the
 * effective task count to {@link #effectiveTasks()}.</p>
 *
 * <p>Seed semantics (see {@code docs/CONTRACT.md}, rule 3): {@code seed == null} means the default,
 * unseeded mode ({@code ThreadLocalRandom}); a non-null seed means repeatability mode.</p>
 */
public final class SimulationConfig {

    private final long totalPoints;
    private final int numTasks;
    private final int numThreads;
    private final Long seed;

    /**
     * Creates an unseeded configuration.
     *
     * @param totalPoints total number of random points N (must be &gt; 0)
     * @param numTasks    number of tasks M the work is split into (must be &gt;= 1)
     * @param numThreads  size of the fixed thread pool (must be &gt;= 1)
     * @throws IllegalArgumentException if any value is out of range
     */
    public SimulationConfig(long totalPoints, int numTasks, int numThreads) {
        this(totalPoints, numTasks, numThreads, null);
    }

    /**
     * Creates a configuration with an optional seed.
     *
     * @param totalPoints total number of random points N (must be &gt; 0)
     * @param numTasks    number of tasks M the work is split into (must be &gt;= 1)
     * @param numThreads  size of the fixed thread pool (must be &gt;= 1)
     * @param seed        seed for repeatability mode, or {@code null} for the unseeded default
     * @throws IllegalArgumentException if any numeric value is out of range
     */
    public SimulationConfig(long totalPoints, int numTasks, int numThreads, Long seed) {
        if (totalPoints <= 0) {
            throw new IllegalArgumentException("totalPoints must be > 0 but was " + totalPoints);
        }
        if (numTasks < 1) {
            throw new IllegalArgumentException("numTasks must be >= 1 but was " + numTasks);
        }
        if (numThreads < 1) {
            throw new IllegalArgumentException("numThreads must be >= 1 but was " + numThreads);
        }
        this.totalPoints = totalPoints;
        this.numTasks = numTasks;
        this.numThreads = numThreads;
        this.seed = seed;
    }

    /**
     * Convenience factory for an unseeded configuration.
     *
     * @param totalPoints total number of random points N
     * @param numTasks    number of tasks M
     * @param numThreads  pool size
     * @return a new unseeded configuration
     */
    public static SimulationConfig of(long totalPoints, int numTasks, int numThreads) {
        return new SimulationConfig(totalPoints, numTasks, numThreads);
    }

    /**
     * Returns a copy of this configuration in repeatability mode.
     *
     * @param newSeed the seed to use
     * @return a new configuration with the given seed
     */
    public SimulationConfig withSeed(long newSeed) {
        return new SimulationConfig(totalPoints, numTasks, numThreads, newSeed);
    }

    /**
     * Returns a copy of this configuration in the unseeded default mode.
     *
     * @return a new configuration without a seed
     */
    public SimulationConfig withoutSeed() {
        return new SimulationConfig(totalPoints, numTasks, numThreads, null);
    }

    /**
     * Returns the total number of random points N.
     *
     * @return N
     */
    public long getTotalPoints() {
        return totalPoints;
    }

    /**
     * Returns the requested number of tasks M.
     *
     * @return M
     */
    public int getNumTasks() {
        return numTasks;
    }

    /**
     * Returns the size of the fixed thread pool.
     *
     * @return the number of threads
     */
    public int getNumThreads() {
        return numThreads;
    }

    /**
     * Returns the seed, or {@code null} in the unseeded default mode.
     *
     * @return the seed or {@code null}
     */
    public Long getSeed() {
        return seed;
    }

    /**
     * Tells whether repeatability mode is active.
     *
     * @return {@code true} if a seed was provided
     */
    public boolean isSeeded() {
        return seed != null;
    }

    /**
     * Returns the number of tasks that actually receive work: {@code min(M, N)}.
     * If M is larger than N, the surplus tasks would get zero points and are never submitted.
     *
     * @return the effective task count (at least 1)
     */
    public int effectiveTasks() {
        return (int) Math.min((long) numTasks, totalPoints);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SimulationConfig)) {
            return false;
        }
        SimulationConfig that = (SimulationConfig) other;
        return totalPoints == that.totalPoints
                && numTasks == that.numTasks
                && numThreads == that.numThreads
                && Objects.equals(seed, that.seed);
    }

    @Override
    public int hashCode() {
        return Objects.hash(totalPoints, numTasks, numThreads, seed);
    }

    @Override
    public String toString() {
        return "SimulationConfig{N=" + totalPoints
                + ", tasks=" + numTasks
                + ", threads=" + numThreads
                + ", seed=" + (seed == null ? "none" : seed) + "}";
    }
}
