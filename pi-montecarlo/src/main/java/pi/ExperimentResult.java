package pi;

import java.util.Locale;

/**
 * One row of the experiment results file. The column order is the team's <strong>frozen CSV
 * schema</strong> ({@link #CSV_HEADER}); Member 4 writes the rows, Member 5 plots them.
 *
 * @param mode        {@code "sequential"} or {@code "parallel"}
 * @param totalPoints N
 * @param numTasks    M (use 1 for sequential rows)
 * @param numThreads  pool size (use 1 for sequential rows)
 * @param cpuCores    {@code Runtime.getRuntime().availableProcessors()}
 * @param runIndex    index of the measured run (0-based; warm-up runs are not recorded)
 * @param piEstimate  the estimate of pi
 * @param absError    {@code |piEstimate - Math.PI|}
 * @param timeMs      wall-clock time of the estimator call in milliseconds
 * @param speedup     {@code Tseq / Tpar}, or {@link #NOT_APPLICABLE} (written as an empty cell)
 * @param efficiency  {@code speedup / threads}, or {@link #NOT_APPLICABLE}
 */
public record ExperimentResult(
        String mode,
        long totalPoints,
        int numTasks,
        int numThreads,
        int cpuCores,
        int runIndex,
        double piEstimate,
        double absError,
        double timeMs,
        double speedup,
        double efficiency) {

    /** The frozen CSV header (11 columns). */
    public static final String CSV_HEADER =
            "mode,N,numTasks,numThreads,cpuCores,runIndex,piEstimate,absError,timeMs,speedup,efficiency";

    /** Marker for "no value"; written as an empty CSV cell. */
    public static final double NOT_APPLICABLE = Double.NaN;

    /** Validates the fields. */
    public ExperimentResult {
        if (mode == null || mode.isBlank() || mode.contains(",") || mode.contains("\n")) {
            throw new IllegalArgumentException("mode must be a non-blank text without commas or line breaks");
        }
        if (totalPoints <= 0 || numTasks < 1 || numThreads < 1 || cpuCores < 1 || runIndex < 0) {
            throw new IllegalArgumentException("invalid numeric field in " + mode + " result");
        }
    }

    /**
     * Formats this result as one CSV line (no trailing newline). Uses a dot as decimal separator
     * regardless of the computer's language settings.
     *
     * @return the CSV row matching {@link #CSV_HEADER}
     */
    public String toCsvRow() {
        return String.join(",",
                mode,
                Long.toString(totalPoints),
                Integer.toString(numTasks),
                Integer.toString(numThreads),
                Integer.toString(cpuCores),
                Integer.toString(runIndex),
                fixed(piEstimate, 10),
                fixed(absError, 10),
                fixed(timeMs, 4),
                optional(speedup),
                optional(efficiency));
    }

    private static String fixed(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    private static String optional(double value) {
        return Double.isNaN(value) ? "" : fixed(value, 4);
    }
}
