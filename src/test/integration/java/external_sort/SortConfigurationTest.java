package external_sort;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("External Sort Configuration")
class SortConfigurationTest extends ExternalSortTestSupport {

    // -------------- Tests: Constructor Initialization -----------------

    @Test
    @DisplayName("Initialize header from CSV file")
    void initializeHeaderFromCsvFile() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City" });

        String[] expected = { "Id", "City", "Population" };

        assertArrayEquals(expected, sorter.header);
    }

    @Test
    @DisplayName("Preserve input file path")
    void preserveInputFilePath() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City" });

        assertEquals(file.toString(), sorter.path);
    }

    @Test
    @DisplayName("Initialize cache with correct dimensions")
    void initializeCacheWithCorrectDimensions() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City" });

        assertEquals(10, sorter.cache.length);
        assertEquals(3, sorter.cache[0].length);
    }

    // -------------- Tests: Column Resolution -----------------

    @Test
    @DisplayName("Resolve column indices in requested order")
    void resolveColumnIndicesInRequestedOrder() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "Population", "City" });

        int[] expected = { 2, 1 };

        assertArrayEquals(expected, sorter.comparator.columnIndices);
    }

    @Test
    @DisplayName("Reject unknown primary column")
    void rejectUnknownColumn() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrowsExactly(RuntimeException.class,
                () -> new ExternalSort(file.toString(), new String[] { "Country" }));
    }

    @Test
    @DisplayName("Reject unknown secondary column")
    void rejectUnknownSecondaryColumn() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrowsExactly(RuntimeException.class, () -> new ExternalSort(
                file.toString(),
                new String[] { "City", "Country" }));
    }

    // -------------- Tests: Comparison Mode Configuration -----------------

    @Test
    @DisplayName("Use AUTO mode by default")
    void useAutoModeByDefault() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City", "Population" });

        Comparateur.Type[] expected = {
                Comparateur.Type.AUTO,
                Comparateur.Type.AUTO
        };

        assertArrayEquals(expected, sorter.comparator.comparisonTypes);
    }

    @Test
    @DisplayName("Initialize explicit comparison modes")
    void initializeExplicitComparisonModes() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City", "Population" },
                "TXT;NUM");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.comparator.comparisonTypes);
    }

    @Test
    @DisplayName("Normalize comparison mode names")
    void normalizeComparisonModeNames() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City", "Population" },
                " txt ; num ");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.comparator.comparisonTypes);
    }

    @Test
    @DisplayName("Use AUTO mode for blank configuration")
    void useAutoModeForBlankConfiguration() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City" },
                "   ");

        Comparateur.Type[] expected = {
                Comparateur.Type.AUTO
        };

        assertArrayEquals(expected, sorter.comparator.comparisonTypes);
    }

    @Test
    @DisplayName("Initialize explicit AUTO mode")
    void initializeExplicitAutoMode() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City" },
                "AUTO");

        assertEquals(
                Comparateur.Type.AUTO,
                sorter.comparator.comparisonTypes[0]);
    }

    @Test
    @DisplayName("Ignore empty comparison types")
    void ignoreEmptyComparisonTypes() throws IOException {
        Path file = createCsv("City;Population\nParis;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City", "Population" },
                "TXT; ;NUM");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.comparator.comparisonTypes);
    }

    // -------------- Tests: Comparison Mode Validation -----------------

    @Test
    @DisplayName("Reject fewer comparison types than columns")
    void rejectFewerTypesThanColumns() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(IllegalArgumentException.class, () -> new ExternalSort(
                file.toString(),
                new String[] { "City", "Population" },
                "TXT"));
    }

    @Test
    @DisplayName("Reject more comparison types than columns")
    void rejectMoreTypesThanColumns() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(IllegalArgumentException.class, () -> new ExternalSort(
                file.toString(),
                new String[] { "City" },
                "TXT;NUM"));
    }

    @Test
    @DisplayName("Reject unknown comparison type")
    void rejectUnknownComparisonType() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(IllegalArgumentException.class, () -> new ExternalSort(
                file.toString(),
                new String[] { "City" },
                "INVALID"));
    }

    // -------------- Tests: CSV File Validation -----------------

    @Test
    @DisplayName("Reject missing CSV file")
    void rejectMissingCsvFile() {
        Path file = tempDir.resolve("missing.csv");

        assertThrows(FileNotFoundException.class,
                () -> new ExternalSort(file.toString(), new String[] { "City" }));
    }

    @Test
    @DisplayName("Reject empty CSV file")
    void rejectEmptyCsvFile() throws IOException {
        Path file = createCsv("");

        assertThrows(IOException.class, () -> new ExternalSort(file.toString(), new String[] { "City" }));
    }

    @Test
    @DisplayName("Accept CSV file containing only a header")
    void acceptCsvContainingOnlyHeader() throws IOException {
        Path file = createCsv("Id;City;Population\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "City" });

        assertArrayEquals(
                new String[] { "Id", "City", "Population" },
                sorter.header);
    }
}