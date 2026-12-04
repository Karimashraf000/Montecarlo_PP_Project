package pi;

import static pi.Assertions.assertEquals;
import static pi.Assertions.assertFalse;
import static pi.Assertions.assertThrows;
import static pi.Assertions.assertTrue;

import java.util.Random;

/** Unit tests for SequentialPiEstimator (5-sigma tolerance and seeded determinism). */
public class SequentialPiEstimatorTest {

    private static final long N_SMALL = 10_000L;
    private static final long N_MEDIUM = 1_000_000L;
    private static final long N_LARGE = 10_000_000L;
    private static final int REPEATS = 20;
    private static final long SEED = 42L;

    private final SequentialPiEstimator estimator = new SequentialPiEstimator();

    private static SimulationConfig config(long n) {
        return SimulationConfig.of(n, 1, 1);
    }

    public void testNameIsClassName() {
        assertEquals("SequentialPiEstimator", estimator.name(), "name()");
    }

    public void testNullConfigIsRejected() {
        assertThrows(NullPointerException.class, () -> estimator.estimatePi(null), "null config");
    }

    public void testInvalidConfigIsRejectedByConfig() {
        assertThrows(IllegalArgumentException.class, () -> SimulationConfig.of(0, 1, 1), "N = 0");
    }

    public void testWithinFiveSigmaForOneMillionPoints() {
        for (int i = 0; i < REPEATS; i++) {
            double estimate = estimator.estimatePi(config(N_MEDIUM));
            assertEquals(Math.PI, estimate, ErrorUtil.tolerance(N_MEDIUM), "N = 1e6, run " + i);
        }
    }

    public void testWithinFiveSigmaForTenMillionPoints() {
        for (int i = 0; i < 5; i++) {
            double estimate = estimator.estimatePi(config(N_LARGE));
            assertEquals(Math.PI, estimate, ErrorUtil.tolerance(N_LARGE), "N = 1e7, run " + i);
        }
    }

    public void testSinglePointGivesZeroOrFour() {
        double estimate = estimator.estimatePi(config(1));
        assertTrue(estimate == 0.0 || estimate == 4.0, "N = 1 must give 0.0 or 4.0 but was " + estimate);
    }

    public void testEstimateStaysInValidRange() {
        for (int i = 0; i < REPEATS; i++) {
            double estimate = estimator.estimatePi(config(1_000));
            assertTrue(estimate >= 0.0 && estimate <= 4.0, "estimate out of [0, 4]: " + estimate);
        }
    }

    public void testErrorShrinksWhenNGrows() {
        double errorSmall = meanAbsoluteError(N_SMALL);
        double errorLarge = meanAbsoluteError(N_MEDIUM);
        assertTrue(errorLarge < errorSmall,
                "mean error for N=1e6 (" + errorLarge + ") must be below N=1e4 (" + errorSmall + ")");
    }

    public void testSeededRunsAreIdentical() {
        SimulationConfig seeded = config(N_MEDIUM).withSeed(SEED);
        double first = estimator.estimatePi(seeded);
        double second = estimator.estimatePi(seeded);
        assertEquals(first, second, 0.0, "same seed must give a bit-for-bit identical estimate");
    }

    public void testDifferentSeedsGiveDifferentEstimates() {
        double first = estimator.estimatePi(config(N_MEDIUM).withSeed(SEED));
        double second = estimator.estimatePi(config(N_MEDIUM).withSeed(SEED + 1));
        assertFalse(first == second, "different seeds should give different estimates");
    }

    public void testUnseededRunsDiffer() {
        double first = estimator.estimatePi(config(N_MEDIUM));
        boolean anyDifferent = false;
        for (int i = 0; i < 3; i++) {
            anyDifferent |= estimator.estimatePi(config(N_MEDIUM)) != first;
        }
        assertTrue(anyDifferent, "unseeded runs should not all be identical");
    }

    public void testSeededRunMatchesReferenceLoop() {
        long n = 100_000L;
        Random random = new Random(SEED);
        long hits = 0;
        for (long i = 0; i < n; i++) {
            double x = random.nextDouble(-1.0, 1.0);
            double y = random.nextDouble(-1.0, 1.0);
            if (x * x + y * y <= 1.0) {
                hits++;
            }
        }
        double expected = 4.0 * hits / n;
        double actual = estimator.estimatePi(config(n).withSeed(SEED));
        assertEquals(expected, actual, 0.0, "must follow the contract sampling rule exactly");
    }

    public void testTasksAndThreadsDoNotChangeSeededResult() {
        double single = estimator.estimatePi(SimulationConfig.of(N_SMALL, 1, 1).withSeed(SEED));
        double many = estimator.estimatePi(SimulationConfig.of(N_SMALL, 16, 8).withSeed(SEED));
        assertEquals(single, many, 0.0, "the sequential estimator ignores tasks and threads");
    }

    private double meanAbsoluteError(long n) {
        double sum = 0.0;
        for (int i = 0; i < REPEATS; i++) {
            sum += ErrorUtil.absoluteError(estimator.estimatePi(config(n)));
        }
        return sum / REPEATS;
    }
}
