package pi;

import static pi.Assertions.assertArrayEquals;
import static pi.Assertions.assertEquals;
import static pi.Assertions.assertThrows;
import static pi.Assertions.assertTrue;

/** Tests for the task-splitting rule {@link ParallelPiEstimator#splitPoints(long, int)} (contract rule 1). */
public class SplitPointsTest {

    private static long sum(long[] sizes) {
        long total = 0;
        for (long s : sizes) {
            total += s;
        }
        return total;
    }

    public void testEvenSplit() {
        assertArrayEquals(new long[] {25, 25, 25, 25}, ParallelPiEstimator.splitPoints(100, 4), "100 / 4");
    }

    public void testNonZeroRemainder() {
        assertArrayEquals(new long[] {4, 3, 3}, ParallelPiEstimator.splitPoints(10, 3), "10 / 3");
    }

    public void testFirstTasksGetTheExtraPoints() {
        assertArrayEquals(new long[] {3, 3, 2, 2, 2}, ParallelPiEstimator.splitPoints(12, 5), "12 / 5");
    }

    public void testSingleTask() {
        assertArrayEquals(new long[] {1_000}, ParallelPiEstimator.splitPoints(1_000, 1), "M = 1");
    }

    public void testMoreTasksThanPoints() {
        assertArrayEquals(new long[] {1, 1, 1}, ParallelPiEstimator.splitPoints(3, 10), "M > N");
    }

    public void testTasksEqualPoints() {
        assertArrayEquals(new long[] {1, 1, 1, 1, 1}, ParallelPiEstimator.splitPoints(5, 5), "M == N");
    }

    public void testSinglePointSingleTask() {
        assertArrayEquals(new long[] {1}, ParallelPiEstimator.splitPoints(1, 1), "N = 1, M = 1");
        assertArrayEquals(new long[] {1}, ParallelPiEstimator.splitPoints(1, 64), "N = 1, M = 64");
    }

    public void testSizesAlwaysSumToNAndDifferByAtMostOne() {
        for (long n = 1; n <= 200; n++) {
            for (int m = 1; m <= 40; m++) {
                long[] sizes = ParallelPiEstimator.splitPoints(n, m);
                assertEquals(n, sum(sizes), "sum for n=" + n + ", m=" + m);
                assertEquals(Math.min(n, m), sizes.length, "task count for n=" + n + ", m=" + m);
                long min = Long.MAX_VALUE;
                long max = Long.MIN_VALUE;
                for (long s : sizes) {
                    min = Math.min(min, s);
                    max = Math.max(max, s);
                    assertTrue(s >= 1, "no zero-point task for n=" + n + ", m=" + m);
                }
                assertTrue(max - min <= 1, "sizes differ by more than 1 for n=" + n + ", m=" + m);
            }
        }
    }

    public void testLargeNSumsExactlyWithoutOverflow() {
        long n = 9_000_000_007L;
        long[] sizes = ParallelPiEstimator.splitPoints(n, 7);
        assertEquals(n, sum(sizes), "sum of a split above Integer.MAX_VALUE");
    }

    public void testVeryLargeNNearLongMax() {
        long n = Long.MAX_VALUE;
        long[] sizes = ParallelPiEstimator.splitPoints(n, 3);
        assertEquals(3, sizes.length, "three tasks");
        assertTrue(sizes[0] - sizes[2] <= 1, "sizes differ by at most one");
        assertEquals(n, sum(sizes), "sum of the split is exactly N");
    }

    public void testInvalidArgumentsThrow() {
        assertThrows(IllegalArgumentException.class, () -> ParallelPiEstimator.splitPoints(0, 4), "n = 0");
        assertThrows(IllegalArgumentException.class, () -> ParallelPiEstimator.splitPoints(-5, 4), "n < 0");
        assertThrows(IllegalArgumentException.class, () -> ParallelPiEstimator.splitPoints(10, 0), "m = 0");
        assertThrows(IllegalArgumentException.class, () -> ParallelPiEstimator.splitPoints(10, -1), "m < 0");
    }

    public void testAgreesWithConfigEffectiveTasks() {
        SimulationConfig c = SimulationConfig.of(7, 20, 4);
        assertEquals(c.effectiveTasks(), ParallelPiEstimator.splitPoints(c.getTotalPoints(), c.getNumTasks()).length,
                "config.effectiveTasks() and splitPoints() must agree");
    }
}
