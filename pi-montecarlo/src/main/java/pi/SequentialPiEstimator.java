package pi;

import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;

/** Single-threaded Monte Carlo pi estimator over [-1, 1) x [-1, 1). */
public final class SequentialPiEstimator implements PiEstimator {

    private static final double AREA_RATIO_FACTOR = 4.0;
    private static final double LOWER_BOUND = -1.0;
    private static final double UPPER_BOUND = 1.0;
    private static final double RADIUS_SQUARED = 1.0;

    @Override
    public double estimatePi(SimulationConfig config) {
        Objects.requireNonNull(config, "config");
        long totalPoints = config.getTotalPoints();
        // Use seeded Random for reproducibility, otherwise ThreadLocalRandom
        RandomGenerator random = config.isSeeded()
                ? new Random(config.getSeed())
                : ThreadLocalRandom.current();
        long hits = countHits(random, totalPoints);
        return AREA_RATIO_FACTOR * hits / totalPoints;
    }

    // Using long to prevent integer overflow for large N
    private static long countHits(RandomGenerator random, long points) {
        long hits = 0;
        for (long i = 0; i < points; i++) {
            double x = random.nextDouble(LOWER_BOUND, UPPER_BOUND);
            double y = random.nextDouble(LOWER_BOUND, UPPER_BOUND);
            if (x * x + y * y <= RADIUS_SQUARED) {
                hits++;
            }
        }
        return hits;
    }
}
