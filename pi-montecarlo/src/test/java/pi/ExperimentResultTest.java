package pi;

import static pi.Assertions.assertEquals;
import static pi.Assertions.assertThrows;
import static pi.Assertions.assertTrue;

/** Tests for the frozen CSV schema in {@link ExperimentResult}. */
public class ExperimentResultTest {

    private static ExperimentResult parallelRow() {
        return new ExperimentResult("parallel", 1_000_000L, 16, 4, 8, 2, 3.14159, 0.00000265, 12.5, 3.2, 0.8);
    }

    public void testHeaderHasElevenColumns() {
        assertEquals(11, ExperimentResult.CSV_HEADER.split(",").length, "header columns");
    }

    public void testRowHasSameNumberOfCellsAsHeader() {
        String row = parallelRow().toCsvRow();
        assertEquals(11, row.split(",", -1).length, "row cells: " + row);
    }

    public void testRowStartsWithModeAndN() {
        assertTrue(parallelRow().toCsvRow().startsWith("parallel,1000000,16,4,8,2,"), "row prefix");
    }

    public void testNotApplicableSpeedupIsEmptyCell() {
        ExperimentResult seq = new ExperimentResult("sequential", 1000, 1, 1, 8, 0, 3.1, 0.04, 1.0,
                ExperimentResult.NOT_APPLICABLE, ExperimentResult.NOT_APPLICABLE);
        String row = seq.toCsvRow();
        assertTrue(row.endsWith(",,"), "speedup and efficiency are empty cells: " + row);
        assertEquals(11, row.split(",", -1).length, "still 11 cells");
    }

    public void testDecimalSeparatorIsAlwaysADot() {
        java.util.Locale previous = java.util.Locale.getDefault();
        try {
            java.util.Locale.setDefault(java.util.Locale.GERMANY);
            String row = parallelRow().toCsvRow();
            assertTrue(row.contains("3.1415900000"), "pi estimate must use a dot: " + row);
            assertTrue(!row.contains("3,14"), "no decimal comma allowed: " + row);
        } finally {
            java.util.Locale.setDefault(previous);
        }
    }

    public void testInvalidFieldsThrow() {
        assertThrows(IllegalArgumentException.class,
                () -> new ExperimentResult("", 10, 1, 1, 1, 0, 3.1, 0.1, 1.0, 1.0, 1.0), "blank mode");
        assertThrows(IllegalArgumentException.class,
                () -> new ExperimentResult("a,b", 10, 1, 1, 1, 0, 3.1, 0.1, 1.0, 1.0, 1.0), "comma in mode");
        assertThrows(IllegalArgumentException.class,
                () -> new ExperimentResult("parallel", 0, 1, 1, 1, 0, 3.1, 0.1, 1.0, 1.0, 1.0), "N = 0");
    }
}
