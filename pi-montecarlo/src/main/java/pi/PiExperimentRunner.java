package pi;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Runs the benchmark experiments, prints a summary table and writes the CSV files.
 *
 * <p>Methodology (see also the report):</p>
 * <ul>
 *   <li>Every configuration is first run {@code --warmup} times (results discarded) so the JIT compiler has
 *       compiled the hot loop, then measured {@code --runs} times with {@link System#nanoTime()}.</li>
 *   <li>The timed region is exactly one {@code estimatePi(config)} call. For the parallel estimator this
 *       <em>includes</em> creating and shutting down the thread pool and submitting the tasks. Nothing is
 *       printed inside the timed region.</li>
 *   <li>Speedup = median(T_sequential) / T_parallel for the same N; efficiency = speedup / threads.
 *       The baseline is the sequential estimator, not the parallel estimator with one thread.</li>
 *   <li>The seed is {@code null} (ThreadLocalRandom) in all benchmarks.</li>
 * </ul>
 *
 * <p>Output files (all in the folder of the {@code --csv} file): the per-run CSV itself,
 * {@code results_summary.csv}, {@code convergence.csv}, {@code numtasks.csv}, {@code machine_info.txt}.</p>
 */
public final class PiExperimentRunner {

    private static final String SEQUENTIAL = "sequential";
    private static final String PARALLEL = "parallel";
    private static final int CORES = Runtime.getRuntime().availableProcessors();
    private static final double NS_PER_MS = 1_000_000.0;
    private static final int MAX_THREADS = 1024;

    private static final String SUMMARY_HEADER = "mode,N,numTasks,numThreads,cpuCores,runs,"
            + "timeMean,timeMedian,timeStd,timeMin,timeMax,"
            + "errMean,errMedian,errStd,errMin,errMax,speedup,efficiency";

    /** Prevents the JIT from treating measured results as unused. */
    private static volatile double blackhole;

    private PiExperimentRunner() {
    }

    /**
     * Entry point used by {@link Main}.
     *
     * @param args command-line arguments (see {@code --help})
     */
    public static void run(String[] args) {
        Options options;
        try {
            options = Options.parse(args);
        } catch (CliException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println("Use --help to see all options.");
            System.exit(2);
            return;
        }
        if (options.help) {
            System.out.println(Options.helpText());
            return;
        }
        try {
            execute(options);
        } catch (IOException e) {
            System.err.println("Error: could not write result files: " + e.getMessage());
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------ experiments

    private static void execute(Options o) throws IOException {
        Path dir = o.csv.toAbsolutePath().getParent();
        Files.createDirectories(dir);
        writeMachineInfo(dir.resolve("machine_info.txt"));
        System.out.println("Cores: " + CORES + " | warm-up: " + o.warmup + " | runs: " + o.runs
                + " | tasks/thread: " + o.tasksPerThread + " | experiment: " + o.experiment);

        if (o.runBasic()) {
            runBasic(o, dir);
        }
        if (o.runConvergence()) {
            runConvergence(o, dir.resolve("convergence.csv"));
        }
        if (o.runTasks()) {
            runNumTasks(o, dir.resolve("numtasks.csv"));
        }
        System.out.println("Done. Files written to " + dir);
    }

    /** Main experiment: sequential baseline + parallel for every N x threads. */
    private static void runBasic(Options o, Path dir) throws IOException {
        List<ExperimentResult> allRuns = new ArrayList<>();
        List<String> summaryRows = new ArrayList<>();
        printTableHeader();
        for (long n : o.points) {
            List<Sample> seq = measure(new SequentialPiEstimator(), SimulationConfig.of(n, 1, 1), o.warmup, o.runs);
            double seqMedian = Stats.median(times(seq));
            allRuns.addAll(toResults(SEQUENTIAL, n, 1, 1, seq, Double.NaN));
            addSummary(summaryRows, SEQUENTIAL, n, 1, 1, seq, Double.NaN);

            for (int threads : o.threads) {
                int tasks = o.tasksPerThread * threads;
                SimulationConfig cfg = SimulationConfig.of(n, tasks, threads);
                List<Sample> par = measure(new ParallelPiEstimator(), cfg, o.warmup, o.runs);
                allRuns.addAll(toResults(PARALLEL, n, tasks, threads, par, seqMedian));
                addSummary(summaryRows, PARALLEL, n, tasks, threads, par, seqMedian);
            }
        }
        writeResults(o.csv, allRuns);
        Files.write(dir.resolve("results_summary.csv"), withHeader(SUMMARY_HEADER, summaryRows),
                StandardCharsets.UTF_8);
        System.out.println("Wrote " + o.csv + " (" + allRuns.size() + " rows) and results_summary.csv");
    }

    /** Convergence: sequential estimator, N = 10^3 .. 10^7, many repetitions per N. */
    private static void runConvergence(Options o, Path file) throws IOException {
        System.out.println("\nConvergence experiment (N = 10^3 .. 10^7, " + o.convergenceRuns + " runs each)");
        List<ExperimentResult> rows = new ArrayList<>();
        PiEstimator seq = new SequentialPiEstimator();
        long n = 1_000L;
        for (int exp = 3; exp <= 7; exp++) {
            List<Sample> samples = measure(seq, SimulationConfig.of(n, 1, 1), 1, o.convergenceRuns);
            rows.addAll(toResults(SEQUENTIAL, n, 1, 1, samples, Double.NaN));
            System.out.printf(Locale.ROOT, "  N=%-10d mean |error| = %.6f   expected sigma = %.6f%n",
                    n, Stats.mean(errors(samples)), ErrorUtil.expectedSigma(n));
            n *= 10;
        }
        writeResults(file, rows);
        System.out.println("Wrote " + file);
    }

    /** numTasks experiment: N and threads fixed, tasks = 1, T, 4T, 16T, 64T, 1024T. */
    private static void runNumTasks(Options o, Path file) throws IOException {
        long n = o.tasksN;
        int t = o.tasksThreads;
        System.out.println("\nnumTasks experiment (N=" + n + ", threads=" + t + ")");
        List<Sample> seq = measure(new SequentialPiEstimator(), SimulationConfig.of(n, 1, 1), o.warmup, o.runs);
        double seqMedian = Stats.median(times(seq));
        Set<Integer> taskCounts = new LinkedHashSet<>();
        taskCounts.add(1);
        for (int factor : new int[] {1, 4, 16, 64, 1024}) {
            taskCounts.add(factor * t);
        }
        List<ExperimentResult> rows = new ArrayList<>(toResults(SEQUENTIAL, n, 1, 1, seq, Double.NaN));
        List<String> unusedSummary = new ArrayList<>();
        printTableHeader();
        addSummary(unusedSummary, SEQUENTIAL, n, 1, 1, seq, Double.NaN);
        for (int tasks : taskCounts) {
            List<Sample> par = measure(new ParallelPiEstimator(), SimulationConfig.of(n, tasks, t), o.warmup, o.runs);
            rows.addAll(toResults(PARALLEL, n, tasks, t, par, seqMedian));
            addSummary(unusedSummary, PARALLEL, n, tasks, t, par, seqMedian);
        }
        writeResults(file, rows);
        System.out.println("Wrote " + file);
    }

    // ------------------------------------------------------------------ measuring

    /** One measured run. */
    private record Sample(double pi, double timeMs) {
        double error() {
            return ErrorUtil.absoluteError(pi);
        }
    }

    /** Warm-up (discarded), then {@code runs} timed calls of {@code estimatePi}. Prints nothing while timing. */
    private static List<Sample> measure(PiEstimator estimator, SimulationConfig cfg, int warmup, int runs) {
        for (int i = 0; i < warmup; i++) {
            blackhole = estimator.estimatePi(cfg);
        }
        List<Sample> samples = new ArrayList<>(runs);
        for (int i = 0; i < runs; i++) {
            long start = System.nanoTime();
            double pi = estimator.estimatePi(cfg);
            long end = System.nanoTime();
            blackhole = pi;
            samples.add(new Sample(pi, (end - start) / NS_PER_MS));
        }
        return samples;
    }

    private static double[] times(List<Sample> samples) {
        return samples.stream().mapToDouble(Sample::timeMs).toArray();
    }

    private static double[] errors(List<Sample> samples) {
        return samples.stream().mapToDouble(Sample::error).toArray();
    }

    // ------------------------------------------------------------------ results / output

    /** Builds one {@link ExperimentResult} per run. {@code seqMedianMs} is NaN for sequential rows. */
    private static List<ExperimentResult> toResults(String mode, long n, int tasks, int threads,
                                                    List<Sample> samples, double seqMedianMs) {
        List<ExperimentResult> rows = new ArrayList<>(samples.size());
        for (int i = 0; i < samples.size(); i++) {
            Sample s = samples.get(i);
            double speedup = ExperimentResult.NOT_APPLICABLE;
            double efficiency = ExperimentResult.NOT_APPLICABLE;
            if (!Double.isNaN(seqMedianMs)) {
                speedup = Stats.speedup(seqMedianMs, Math.max(s.timeMs(), 1e-6));
                efficiency = Stats.efficiency(speedup, threads);
            }
            rows.add(new ExperimentResult(mode, n, tasks, threads, CORES, i, s.pi(), s.error(),
                    s.timeMs(), speedup, efficiency));
        }
        return rows;
    }

    /** Adds one summary CSV row and prints the same configuration as a console table line. */
    private static void addSummary(List<String> csvRows, String mode, long n, int tasks, int threads,
                                   List<Sample> samples, double seqMedianMs) {
        double[] t = times(samples);
        double[] e = errors(samples);
        double speedup = Double.NaN;
        double efficiency = Double.NaN;
        if (!Double.isNaN(seqMedianMs)) {
            speedup = Stats.speedup(seqMedianMs, Math.max(Stats.median(t), 1e-6));
            efficiency = Stats.efficiency(speedup, threads);
        }
        csvRows.add(String.join(",", mode, Long.toString(n), Integer.toString(tasks), Integer.toString(threads),
                Integer.toString(CORES), Integer.toString(samples.size()),
                f(Stats.mean(t), 4), f(Stats.median(t), 4), f(Stats.stdDev(t), 4),
                f(Stats.min(t), 4), f(Stats.max(t), 4),
                f(Stats.mean(e), 8), f(Stats.median(e), 8), f(Stats.stdDev(e), 8),
                f(Stats.min(e), 8), f(Stats.max(e), 8),
                Double.isNaN(speedup) ? "" : f(speedup, 4), Double.isNaN(efficiency) ? "" : f(efficiency, 4)));
        System.out.printf(Locale.ROOT, "%-10s %11d %7d %4d | %9.2f %9.2f %8.2f %9.2f %9.2f | %9.6f %9.6f | %8s %7s%n",
                mode, n, tasks, threads,
                Stats.mean(t), Stats.median(t), Stats.stdDev(t), Stats.min(t), Stats.max(t),
                Stats.mean(e), Stats.median(e),
                Double.isNaN(speedup) ? "-" : f(speedup, 2), Double.isNaN(efficiency) ? "-" : f(efficiency, 2));
    }

    private static void printTableHeader() {
        System.out.println();
        System.out.printf("%-10s %11s %7s %4s | %9s %9s %8s %9s %9s | %9s %9s | %8s %7s%n",
                "mode", "N", "tasks", "thr", "mean ms", "median", "std", "min", "max", "err mean", "err med",
                "speedup", "effic.");
        System.out.println("-".repeat(130));
    }

    private static void writeResults(Path file, List<ExperimentResult> rows) throws IOException {
        List<String> lines = new ArrayList<>(rows.size() + 1);
        lines.add(ExperimentResult.CSV_HEADER);
        for (ExperimentResult r : rows) {
            lines.add(r.toCsvRow());
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    private static List<String> withHeader(String header, List<String> rows) {
        List<String> lines = new ArrayList<>(rows.size() + 1);
        lines.add(header);
        lines.addAll(rows);
        return lines;
    }

    private static String f(double value, int decimals) {
        return String.format(Locale.ROOT, "%." + decimals + "f", value);
    }

    // ------------------------------------------------------------------ machine info

    private static void writeMachineInfo(Path file) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("date: " + LocalDateTime.now());
        lines.add("cpu: " + cpuModel());
        lines.add("cores (availableProcessors): " + CORES);
        lines.add("ram: " + totalRam());
        lines.add("os: " + System.getProperty("os.name") + " " + System.getProperty("os.version")
                + " (" + System.getProperty("os.arch") + ")");
        lines.add("java: " + System.getProperty("java.version") + " (" + System.getProperty("java.vm.name") + ")");
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    private static String totalRam() {
        try {
            if (ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os) {
                return os.getTotalMemorySize() / (1024 * 1024) + " MB";
            }
        } catch (RuntimeException | LinkageError e) {
            // fall through
        }
        return "unknown";
    }

    private static String cpuModel() {
        try {
            String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
            if (os.contains("win")) {
                String id = System.getenv("PROCESSOR_IDENTIFIER");
                return id == null ? "unknown" : id;
            }
            if (os.contains("mac")) {
                return firstLine(new ProcessBuilder("sysctl", "-n", "machdep.cpu.brand_string"));
            }
            for (String line : Files.readAllLines(Paths.get("/proc/cpuinfo"))) {
                if (line.startsWith("model name")) {
                    return line.substring(line.indexOf(':') + 1).trim();
                }
            }
        } catch (IOException | RuntimeException e) {
            // fall through
        }
        return "unknown";
    }

    private static String firstLine(ProcessBuilder pb) throws IOException {
        Process p = pb.redirectErrorStream(true).start();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line = r.readLine();
            return line == null ? "unknown" : line.trim();
        }
    }

    // ------------------------------------------------------------------ command line

    /** Raised for invalid command-line input; the message is shown to the user without a stack trace. */
    private static final class CliException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        CliException(String message) {
            super(message);
        }
    }

    /** Parsed command-line options with defaults. */
    private static final class Options {
        private List<Long> points = List.of(100_000L, 1_000_000L, 10_000_000L, 100_000_000L);
        private List<Integer> threads = List.of(1, 2, 4, 8);
        private int tasksPerThread = 4;
        private int warmup = 3;
        private int runs = 7;
        private Path csv = Paths.get("results", "results_runs.csv");
        private String experiment = "basic";
        private int convergenceRuns = 10;
        private long tasksN = 10_000_000L;
        private int tasksThreads = CORES;
        private boolean help;

        boolean runBasic() {
            return experiment.equals("basic") || experiment.equals("all");
        }

        boolean runConvergence() {
            return experiment.equals("convergence") || experiment.equals("all");
        }

        boolean runTasks() {
            return experiment.equals("tasks") || experiment.equals("all");
        }

        static Options parse(String[] args) {
            Options o = new Options();
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                String value = null;
                int eq = arg.indexOf('=');
                if (arg.startsWith("--") && eq > 0) {
                    value = arg.substring(eq + 1);
                    arg = arg.substring(0, eq);
                }
                if (arg.equals("--help") || arg.equals("-h")) {
                    o.help = true;
                    return o;
                }
                if (!arg.startsWith("--")) {
                    throw new CliException("unexpected argument '" + arg + "'");
                }
                if (value == null) {
                    if (i + 1 >= args.length) {
                        throw new CliException("option " + arg + " needs a value");
                    }
                    value = args[++i];
                }
                o.apply(arg, value);
            }
            return o;
        }

        private void apply(String name, String value) {
            switch (name) {
                case "--points" -> points = parseList(name, value, 1, Long.MAX_VALUE);
                case "--threads" -> threads = parseList(name, value, 1, MAX_THREADS).stream()
                        .map(Long::intValue).toList();
                case "--tasks-per-thread" -> tasksPerThread = (int) parseNumber(name, value, 1, 100_000);
                case "--warmup" -> warmup = (int) parseNumber(name, value, 0, 1_000);
                case "--runs" -> runs = (int) parseNumber(name, value, 1, 10_000);
                case "--csv" -> {
                    if (value.isBlank()) {
                        throw new CliException("--csv needs a file name");
                    }
                    csv = Paths.get(value);
                }
                case "--experiment" -> {
                    if (!List.of("basic", "convergence", "tasks", "all").contains(value)) {
                        throw new CliException("--experiment must be basic, convergence, tasks or all but was '"
                                + value + "'");
                    }
                    experiment = value;
                }
                case "--convergence-runs" -> convergenceRuns = (int) parseNumber(name, value, 1, 10_000);
                case "--tasks-n" -> tasksN = parseNumber(name, value, 1, Long.MAX_VALUE);
                case "--tasks-threads" -> tasksThreads = (int) parseNumber(name, value, 1, MAX_THREADS);
                default -> throw new CliException("unknown option '" + name + "'");
            }
        }

        private static List<Long> parseList(String name, String text, long min, long max) {
            if (text.isBlank()) {
                throw new CliException(name + " needs a non-empty comma-separated list, e.g. 1,2,4");
            }
            List<Long> result = new ArrayList<>();
            for (String part : text.split(",", -1)) {
                if (part.isBlank()) {
                    throw new CliException(name + " has an empty entry in '" + text + "'");
                }
                result.add(parseNumber(name, part, min, max));
            }
            return result;
        }

        private static long parseNumber(String name, String text, long min, long max) {
            long number;
            try {
                number = new BigDecimal(text.trim()).longValueExact(); // also accepts 1e6
            } catch (NumberFormatException | ArithmeticException e) {
                throw new CliException(name + " expects whole numbers but got '" + text.trim() + "'");
            }
            if (number < min || number > max) {
                throw new CliException(name + " must be between " + min + " and " + max + " but was " + number);
            }
            return number;
        }

        static String helpText() {
            return String.join(System.lineSeparator(),
                    "Monte Carlo pi benchmark (sequential vs parallel)",
                    "",
                    "Usage: java -cp out/main pi.Main [options]",
                    "",
                    "  --points N1,N2,...      numbers of random points (default 100000,1000000,10000000,100000000;"
                            + " 1e6 notation allowed)",
                    "  --threads T1,T2,...     pool sizes to test (default 1,2,4,8)",
                    "  --tasks-per-thread K    numTasks = K x threads (default 4)",
                    "  --warmup W              unmeasured warm-up runs per configuration (default 3)",
                    "  --runs R                measured runs per configuration (default 7)",
                    "  --csv FILE              per-run CSV (default results/results_runs.csv);"
                            + " the other files are written next to it",
                    "  --experiment NAME       basic (default) | convergence | tasks | all",
                    "  --convergence-runs R    repetitions per N in the convergence experiment (default 10)",
                    "  --tasks-n N             N for the numTasks experiment (default 10000000)",
                    "  --tasks-threads T       pool size for the numTasks experiment (default = number of cores)",
                    "  --help                  show this text",
                    "",
                    "Quick test:  java -cp out/main pi.Main --points 100000,1000000 --threads 1,2"
                            + " --warmup 1 --runs 3");
        }
    }
}
