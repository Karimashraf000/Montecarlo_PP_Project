package pi;

import java.util.Arrays;

/**
 * Small statistics helpers shared by the experiment runner (Member 4) and the tests.
 * All methods are pure functions; arrays are never modified.
 */
public final class Stats {

    private Stats() {
    }

    /**
     * Arithmetic mean.
     *
     * @param values the sample (non-empty)
     * @return the mean
     */
    public static double mean(double[] values) {
        requireNonEmpty(values);
        double sum = 0.0;
        for (double v : values) {
            sum += v;
        }
        return sum / values.length;
    }

    /**
     * Median (average of the two middle values for an even-sized sample).
     *
     * @param values the sample (non-empty)
     * @return the median
     */
    public static double median(double[] values) {
        requireNonEmpty(values);
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        int mid = sorted.length / 2;
        return sorted.length % 2 == 1 ? sorted[mid] : (sorted[mid - 1] + sorted[mid]) / 2.0;
    }

    /**
     * Sample standard deviation (divides by n - 1). Returns 0 for a single value.
     *
     * @param values the sample (non-empty)
     * @return the standard deviation
     */
    public static double stdDev(double[] values) {
        requireNonEmpty(values);
        if (values.length == 1) {
            return 0.0;
        }
        double mean = mean(values);
        double squares = 0.0;
        for (double v : values) {
            squares += (v - mean) * (v - mean);
        }
        return Math.sqrt(squares / (values.length - 1));
    }

    /**
     * Smallest value.
     *
     * @param values the sample (non-empty)
     * @return the minimum
     */
    public static double min(double[] values) {
        requireNonEmpty(values);
        double result = values[0];
        for (double v : values) {
            result = Math.min(result, v);
        }
        return result;
    }

    /**
     * Largest value.
     *
     * @param values the sample (non-empty)
     * @return the maximum
     */
    public static double max(double[] values) {
        requireNonEmpty(values);
        double result = values[0];
        for (double v : values) {
            result = Math.max(result, v);
        }
        return result;
    }

    /**
     * Speedup {@code Tseq / Tpar}.
     *
     * @param sequentialMs sequential time (must be &gt; 0)
     * @param parallelMs   parallel time (must be &gt; 0)
     * @return the speedup
     */
    public static double speedup(double sequentialMs, double parallelMs) {
        if (sequentialMs <= 0 || parallelMs <= 0) {
            throw new IllegalArgumentException("times must be > 0");
        }
        return sequentialMs / parallelMs;
    }

    /**
     * Parallel efficiency {@code speedup / threads}.
     *
     * @param speedup the speedup
     * @param threads number of threads (must be &gt;= 1)
     * @return the efficiency
     */
    public static double efficiency(double speedup, int threads) {
        if (threads < 1) {
            throw new IllegalArgumentException("threads must be >= 1");
        }
        return speedup / threads;
    }

    private static void requireNonEmpty(double[] values) {
        if (values == null || values.length == 0) {
            throw new IllegalArgumentException("values must not be empty");
        }
    }
}
