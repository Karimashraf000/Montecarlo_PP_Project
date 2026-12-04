package pi;

import static pi.Assertions.assertEquals;
import static pi.Assertions.assertThrows;

/** Unit tests for ErrorUtil. */
public class ErrorUtilTest {

    private static final double EXACT = 1e-12;

    public void testAbsoluteErrorOfPiIsZero() {
        assertEquals(0.0, ErrorUtil.absoluteError(Math.PI), EXACT, "error of exact pi");
    }

    public void testAbsoluteErrorIsSymmetric() {
        double below = ErrorUtil.absoluteError(Math.PI - 0.1);
        double above = ErrorUtil.absoluteError(Math.PI + 0.1);
        assertEquals(0.1, below, EXACT, "estimate below pi");
        assertEquals(0.1, above, EXACT, "estimate above pi");
    }

    public void testAbsoluteErrorForTypicalEstimates() {
        assertEquals(Math.PI, ErrorUtil.absoluteError(0.0), EXACT, "estimate 0");
        assertEquals(4.0 - Math.PI, ErrorUtil.absoluteError(4.0), EXACT, "estimate 4");
    }

    public void testExpectedSigmaMatchesContractValues() {
        assertEquals(0.0052, ErrorUtil.expectedSigma(100_000L), 0.0001, "N = 1e5");
        assertEquals(0.0016, ErrorUtil.expectedSigma(1_000_000L), 0.0001, "N = 1e6");
        assertEquals(0.0005, ErrorUtil.expectedSigma(10_000_000L), 0.0001, "N = 1e7");
    }

    public void testQuadruplingNHalvesSigma() {
        double sigma = ErrorUtil.expectedSigma(250_000L);
        double sigmaQuadruple = ErrorUtil.expectedSigma(1_000_000L);
        assertEquals(sigma / 2.0, sigmaQuadruple, EXACT, "4x more points -> half the error");
    }

    public void testHundredTimesMorePointsGivesTenTimesSmallerSigma() {
        double ratio = ErrorUtil.expectedSigma(10_000L) / ErrorUtil.expectedSigma(1_000_000L);
        assertEquals(10.0, ratio, EXACT, "one more decimal digit needs 100x more points");
    }

    public void testExpectedSigmaWorksForLargeLongValues() {
        double sigma = ErrorUtil.expectedSigma(3_000_000_000L);
        assertEquals(1.64 / Math.sqrt(3.0e9), sigma, EXACT, "N = 3e9 (above Integer.MAX_VALUE)");
    }

    public void testToleranceIsFiveSigma() {
        long n = 1_000_000L;
        assertEquals(5.0 * 1.64 / Math.sqrt(n), ErrorUtil.tolerance(n), EXACT, "5 * 1.64 / sqrt(N)");
    }

    public void testNonPositiveNIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ErrorUtil.expectedSigma(0), "sigma, N = 0");
        assertThrows(IllegalArgumentException.class, () -> ErrorUtil.expectedSigma(-5), "sigma, N < 0");
        assertThrows(IllegalArgumentException.class, () -> ErrorUtil.tolerance(0), "tolerance, N = 0");
    }
}
