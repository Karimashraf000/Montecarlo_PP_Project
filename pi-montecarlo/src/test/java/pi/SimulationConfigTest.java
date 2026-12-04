package pi;

import static pi.Assertions.assertEquals;
import static pi.Assertions.assertFalse;
import static pi.Assertions.assertThrows;
import static pi.Assertions.assertTrue;

/** Tests for {@link SimulationConfig} (Member 1). */
public class SimulationConfigTest {

    public void testValidConfigStoresValues() {
        SimulationConfig c = new SimulationConfig(1_000_000L, 16, 4);
        assertEquals(1_000_000L, c.getTotalPoints(), "totalPoints");
        assertEquals(16, c.getNumTasks(), "numTasks");
        assertEquals(4, c.getNumThreads(), "numThreads");
    }

    public void testDefaultIsUnseeded() {
        SimulationConfig c = SimulationConfig.of(100, 2, 2);
        assertFalse(c.isSeeded(), "default config must be unseeded");
        assertEquals(null, c.getSeed(), "seed must be null by default");
    }

    public void testWithSeedAndWithoutSeed() {
        SimulationConfig c = SimulationConfig.of(100, 2, 2).withSeed(42L);
        assertTrue(c.isSeeded(), "withSeed must activate repeatability mode");
        assertEquals(Long.valueOf(42L), c.getSeed(), "seed value");
        assertFalse(c.withoutSeed().isSeeded(), "withoutSeed must clear the seed");
    }

    public void testSeedZeroAndNegativeAreValid() {
        assertTrue(SimulationConfig.of(10, 1, 1).withSeed(0L).isSeeded(), "seed 0 is a real seed");
        assertTrue(SimulationConfig.of(10, 1, 1).withSeed(-5L).isSeeded(), "negative seed is allowed");
    }

    public void testInvalidTotalPointsThrows() {
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(0, 1, 1), "N = 0");
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(-1, 1, 1), "N = -1");
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(Long.MIN_VALUE, 1, 1), "N = MIN");
    }

    public void testInvalidNumTasksThrows() {
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(10, 0, 1), "M = 0");
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(10, -3, 1), "M = -3");
    }

    public void testInvalidNumThreadsThrows() {
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(10, 1, 0), "threads = 0");
        assertThrows(IllegalArgumentException.class, () -> new SimulationConfig(10, 1, -2), "threads = -2");
    }

    public void testMoreTasksThanPointsIsAllowed() {
        SimulationConfig c = new SimulationConfig(3, 10, 2);
        assertEquals(10, c.getNumTasks(), "requested M is kept");
        assertEquals(3, c.effectiveTasks(), "effective tasks are clamped to N");
    }

    public void testEffectiveTasks() {
        assertEquals(8, SimulationConfig.of(1_000, 8, 4).effectiveTasks(), "M < N");
        assertEquals(5, SimulationConfig.of(5, 5, 4).effectiveTasks(), "M == N");
        assertEquals(1, SimulationConfig.of(1, 64, 4).effectiveTasks(), "N == 1");
    }

    public void testLargeTotalPointsDoNotOverflow() {
        SimulationConfig c = SimulationConfig.of(3_000_000_000L, 8, 4);
        assertEquals(3_000_000_000L, c.getTotalPoints(), "N above Integer.MAX_VALUE must be kept exactly");
    }

    public void testEqualsAndHashCode() {
        SimulationConfig a = new SimulationConfig(100, 4, 2, 7L);
        SimulationConfig b = new SimulationConfig(100, 4, 2, 7L);
        assertEquals(a, b, "same values are equal");
        assertEquals(a.hashCode(), b.hashCode(), "equal objects have equal hash codes");
        assertFalse(a.equals(a.withoutSeed()), "different seed means different config");
        assertFalse(a.equals(SimulationConfig.of(101, 4, 2).withSeed(7L)), "different N means different config");
    }

    public void testToStringContainsAllValues() {
        String text = new SimulationConfig(123, 4, 2, 9L).toString();
        assertTrue(text.contains("123") && text.contains("4") && text.contains("2") && text.contains("9"),
                "toString should show N, tasks, threads and seed: " + text);
    }
}
