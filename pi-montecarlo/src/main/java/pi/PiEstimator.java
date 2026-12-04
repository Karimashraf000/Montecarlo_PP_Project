package pi;

/**
 * Strategy interface for estimating &pi; with a Monte Carlo simulation.
 *
 * <p>Implementations: {@link SequentialPiEstimator} and {@link ParallelPiEstimator}. Both must use the
 * <strong>same sampling rule</strong> (see {@code docs/CONTRACT.md}) so that their results can be
 * compared. Estimators never print anything; reporting is the job of {@link PiExperimentRunner}.</p>
 */
public interface PiEstimator {

    /**
     * Estimates &pi; for the given configuration.
     *
     * @param config the run parameters (N, tasks, threads, optional seed); must not be {@code null}
     * @return the estimate {@code 4.0 * hits / totalPoints}
     */
    double estimatePi(SimulationConfig config);

    /**
     * Returns a short name used in tables and CSV files (for example {@code "SequentialPiEstimator"}).
     *
     * @return the display name
     */
    default String name() {
        return getClass().getSimpleName();
    }
}
