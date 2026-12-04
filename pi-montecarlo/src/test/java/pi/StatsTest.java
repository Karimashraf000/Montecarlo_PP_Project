package pi;

import static pi.Assertions.assertEquals;
import static pi.Assertions.assertThrows;

/** Tests for {@link Stats}. */
public class StatsTest {

    private static final double EPS = 1e-12;

    public void testMean() {
        assertEquals(2.5, Stats.mean(new double[] {1, 2, 3, 4}), EPS, "mean");
    }

    public void testMedianOddAndEven() {
        assertEquals(3.0, Stats.median(new double[] {5, 1, 3}), EPS, "odd median");
        assertEquals(2.5, Stats.median(new double[] {4, 1, 3, 2}), EPS, "even median");
    }

    public void testMedianDoesNotModifyInput() {
        double[] data = {3, 1, 2};
        Stats.median(data);
        assertEquals(3.0, data[0], EPS, "input array must stay untouched");
    }

    public void testSampleStdDev() {
        assertEquals(Math.sqrt(2.5), Stats.stdDev(new double[] {1, 2, 3, 4, 5}), EPS, "sample std dev");
    }

    public void testStdDevOfSingleValueIsZero() {
        assertEquals(0.0, Stats.stdDev(new double[] {42}), EPS, "single value");
    }

    public void testMinMax() {
        double[] data = {4, -2, 9, 0};
        assertEquals(-2.0, Stats.min(data), EPS, "min");
        assertEquals(9.0, Stats.max(data), EPS, "max");
    }

    public void testSpeedupAndEfficiency() {
        double speedup = Stats.speedup(800.0, 250.0);
        assertEquals(3.2, speedup, EPS, "speedup");
        assertEquals(0.8, Stats.efficiency(speedup, 4), EPS, "efficiency");
    }

    public void testInvalidInputsThrow() {
        assertThrows(IllegalArgumentException.class, () -> Stats.mean(new double[0]), "empty mean");
        assertThrows(IllegalArgumentException.class, () -> Stats.speedup(0, 1), "zero sequential time");
        assertThrows(IllegalArgumentException.class, () -> Stats.efficiency(2.0, 0), "zero threads");
    }
}
