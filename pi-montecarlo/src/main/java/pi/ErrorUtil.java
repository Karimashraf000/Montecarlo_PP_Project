package pi;

/** Helper methods for error and sigma calculations. */
public final class ErrorUtil {

    /** 4 * sqrt(p * (1 - p)) for p = pi / 4. */
    public static final double SIGMA_CONSTANT = 1.64;

    /** Statistical tolerance in standard deviations. */
    public static final double TOLERANCE_SIGMAS = 5.0;

    private ErrorUtil() {
    }

    /** Returns |estimate - pi|. */
    public static double absoluteError(double estimate) {
        return Math.abs(estimate - Math.PI);
    }

    /** Returns the expected standard deviation 1.64 / sqrt(n); n must be > 0. */
    public static double expectedSigma(long n) {
        if (n <= 0) {
            throw new IllegalArgumentException("n must be > 0 but was " + n);
        }
        return SIGMA_CONSTANT / Math.sqrt(n);
    }

    /** Returns the test tolerance: 5 * expectedSigma(n). */
    public static double tolerance(long n) {
        return TOLERANCE_SIGMAS * expectedSigma(n);
    }
}
