package pi;

/**
 * Runs experiments for different configurations and prints / records the results.
 *
 * <p><strong>STUB - owner: Member 4.</strong> Implement the CLI (<code>--points --threads --runs --warmup
 * --csv --help</code>), warm-up and repeated timing, speedup/efficiency, console summary table and CSV
 * export using {@link ExperimentResult} and {@link Stats}. {@link Main} already calls
 * {@link #run(String[])}, so nothing else needs to change.</p>
 */
public final class PiExperimentRunner {

    private PiExperimentRunner() {
    }

    /**
     * Entry point used by {@link Main}.
     *
     * @param args command-line arguments
     */
    public static void run(String[] args) {
        System.out.println("PiExperimentRunner is not implemented yet (Member 4).");
        System.out.println("Arguments received: " + String.join(" ", args));
        System.out.println("Frozen CSV schema: " + ExperimentResult.CSV_HEADER);
    }
}
