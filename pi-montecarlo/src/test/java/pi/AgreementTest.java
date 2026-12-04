package pi;

import static pi.Assertions.assertEquals;
import static pi.Assertions.assertTrue;

/** Statistical agreement checks between sequential and parallel estimators. */
public class AgreementTest {

    private static final long[] POINT_COUNTS = {100_000L, 1_000_000L, 10_000_000L};
    private static final int THREADS = 4;
    private static final int TASKS_PER_THREAD = 4;
    // Standard deviation of the difference of two independent estimates is sqrt(2) * sigma
    private static final double DIFFERENCE_FACTOR = Math.sqrt(2.0);

    private final PiEstimator sequential = new SequentialPiEstimator();
    private final PiEstimator parallel = new ParallelPiEstimator();

    private static double differenceTolerance(long n) {
        return DIFFERENCE_FACTOR * ErrorUtil.tolerance(n);
    }

    public void testSequentialAndParallelAgree() {
        for (long n : POINT_COUNTS) {
            SimulationConfig config = SimulationConfig.of(n, THREADS * TASKS_PER_THREAD, THREADS);
            double seq = sequential.estimatePi(config);
            double par = parallel.estimatePi(config);
            assertEquals(seq, par, differenceTolerance(n), "|seq - par| for N = " + n);
        }
    }

    public void testBothEstimatorsAreCloseToPi() {
        for (long n : POINT_COUNTS) {
            SimulationConfig config = SimulationConfig.of(n, THREADS * TASKS_PER_THREAD, THREADS);
            assertEquals(Math.PI, sequential.estimatePi(config), ErrorUtil.tolerance(n), "sequential, N = " + n);
            assertEquals(Math.PI, parallel.estimatePi(config), ErrorUtil.tolerance(n), "parallel, N = " + n);
        }
    }

    public void testAgreementWithOneThreadAndOneTask() {
        long n = 1_000_000L;
        SimulationConfig config = SimulationConfig.of(n, 1, 1);
        assertEquals(sequential.estimatePi(config), parallel.estimatePi(config),
                differenceTolerance(n), "1 thread, 1 task");
    }

    public void testAgreementWhenTasksAreMoreThanThreads() {
        long n = 1_000_000L;
        SimulationConfig config = SimulationConfig.of(n, 64, 2);
        assertEquals(sequential.estimatePi(config), parallel.estimatePi(config),
                differenceTolerance(n), "64 tasks on 2 threads");
    }

    public void testParallelErrorShrinksWhenNGrows() {
        double errorSmall = meanParallelError(10_000L);
        double errorLarge = meanParallelError(1_000_000L);
        assertTrue(errorLarge < errorSmall,
                "parallel mean error for N=1e6 (" + errorLarge + ") must be below N=1e4 (" + errorSmall + ")");
    }

    private double meanParallelError(long n) {
        final int repeats = 20;
        double sum = 0.0;
        for (int i = 0; i < repeats; i++) {
            sum += ErrorUtil.absoluteError(parallel.estimatePi(SimulationConfig.of(n, THREADS * TASKS_PER_THREAD, THREADS)));
        }
        return sum / repeats;
    }
}
