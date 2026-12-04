package pi;

/**
 * Single entry point of the project: {@code java -cp out/main pi.Main [options]}.
 * It contains no logic and only delegates to {@link PiExperimentRunner}.
 */
public final class Main {

    private Main() {
    }

    /**
     * Program entry point.
     *
     * @param args command-line arguments, passed on unchanged
     */
    public static void main(String[] args) {
        PiExperimentRunner.run(args);
    }
}
