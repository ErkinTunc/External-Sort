package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("External Sort Configuration")
class SortConfigurationTest extends ExternalSortTestSupport {

    // ----- Constants -----

    private static final int EXPECTED_DEFAULT_CACHE_CAPACITY = 10;
    private static final int EXPECTED_COLUMN_COUNT = 3;
    private static final int SORTER_INSTANCE_COUNT = 5;

    private static final String UNKNOWN_COLUMN = "Country";
    private static final String INVALID_COMPARISON_MODE = "INVALID";

    private static final int SMALL_CACHE_CAPACITY = 3;

    // ----- Fields -----

    private Path standardCsv;

    // ----- Setup -----

    @BeforeEach
    void setUp() throws IOException {
        standardCsv = createCsv("Id;City;Population\n1;Paris;200\n");
    }

    // ----- Tests: Constructor Initialization -----

    @Test
    @DisplayName("Initialize header from CSV file")
    void initializeHeaderFromCsvFile() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN });

        String[] expected = { "Id", "City", "Population" };

        assertArrayEquals(expected, sorter.getHeader());
    }

    @Test
    @DisplayName("Preserve input file path")
    void preserveInputFilePath() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN });

        assertEquals(standardCsv.toString(), sorter.getPath());
    }

    @Test
    @DisplayName("Initialize cache with correct dimensions")
    void initializeCacheWithCorrectDimensions() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN });

        assertEquals(EXPECTED_DEFAULT_CACHE_CAPACITY, sorter.getCacheCapacity());
        assertEquals(EXPECTED_COLUMN_COUNT, sorter.getCacheColumnCount());
    }

    // ----- Tests: Column Resolution -----

    @Test
    @DisplayName("Resolve column indices in requested order")
    void resolveColumnIndicesInRequestedOrder() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { POPULATION_COLUMN, CITY_COLUMN });

        int[] expected = { 2, 1 };

        assertArrayEquals(expected, sorter.getComparator().getColumnIndices());
    }

    @Test
    @DisplayName("Reject unknown primary column")
    void rejectUnknownColumn() throws IOException {
        assertThrowsExactly(RuntimeException.class,
                () -> new ExternalSort(standardCsv.toString(), new String[] { UNKNOWN_COLUMN }));
    }

    @Test
    @DisplayName("Reject unknown secondary column")
    void rejectUnknownSecondaryColumn() throws IOException {
        assertThrowsExactly(RuntimeException.class, () -> new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN, UNKNOWN_COLUMN }));
    }

    // ----- Tests: Comparison Mode Configuration -----

    @Test
    @DisplayName("Use AUTO mode by default")
    void useAutoModeByDefault() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN, POPULATION_COLUMN });

        Comparateur.Type[] expected = {
                Comparateur.Type.AUTO,
                Comparateur.Type.AUTO
        };

        assertArrayEquals(expected, sorter.getComparator().getComparisonTypes());
    }

    @Test
    @DisplayName("Initialize explicit comparison modes")
    void initializeExplicitComparisonModes() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN, POPULATION_COLUMN },
                TEXT_NUMERIC_MODES);

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.getComparator().getComparisonTypes());
    }

    @Test
    @DisplayName("Normalize comparison mode names")
    void normalizeComparisonModeNames() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN, POPULATION_COLUMN },
                " txt ; num ");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.getComparator().getComparisonTypes());
    }

    @Test
    @DisplayName("Use AUTO mode for blank configuration")
    void useAutoModeForBlankConfiguration() throws IOException {
        ExternalSort sorter = new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN },
                "   ");

        Comparateur.Type[] expected = {
                Comparateur.Type.AUTO
        };

        assertArrayEquals(expected, sorter.getComparator().getComparisonTypes());
    }

    @Test
    @DisplayName("Initialize explicit AUTO mode")
    void initializeExplicitAutoMode() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { CITY_COLUMN },
                AUTO_MODE);

        assertEquals(
                Comparateur.Type.AUTO,
                sorter.getComparator().getComparisonTypes()[0]);
    }

    @Test
    @DisplayName("Ignore empty comparison types")
    void ignoreEmptyComparisonTypes() throws IOException {
        Path file = createCsv("City;Population\nParis;200\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { CITY_COLUMN, POPULATION_COLUMN },
                "TXT; ;NUM");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.getComparator().getComparisonTypes());
    }

    // ----- Tests: Comparison Mode Validation -----

    @Test
    @DisplayName("Reject fewer comparison types than columns")
    void rejectFewerTypesThanColumns() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN, POPULATION_COLUMN },
                TEXT_MODE));
    }

    @Test
    @DisplayName("Reject more comparison types than columns")
    void rejectMoreTypesThanColumns() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN },
                TEXT_NUMERIC_MODES));
    }

    @Test
    @DisplayName("Reject unknown comparison type")
    void rejectUnknownComparisonType() throws IOException {
        assertThrows(IllegalArgumentException.class, () -> new ExternalSort(
                standardCsv.toString(),
                new String[] { CITY_COLUMN },
                INVALID_COMPARISON_MODE));
    }

    // ----- Tests: CSV File Validation -----

    @Test
    @DisplayName("Reject missing CSV file")
    void rejectMissingCsvFile() {
        Path file = tempDir.resolve(MISSING_FILE_NAME);

        assertThrows(FileNotFoundException.class,
                () -> new ExternalSort(file.toString(), new String[] { CITY_COLUMN }));
    }

    @Test
    @DisplayName("Reject empty CSV file")
    void rejectEmptyCsvFile() throws IOException {
        Path file = createCsv("");

        assertThrows(IOException.class, () -> new ExternalSort(file.toString(), new String[] { CITY_COLUMN }));
    }

    @Test
    @DisplayName("Accept CSV file containing only a header")
    void acceptCsvContainingOnlyHeader() throws IOException {
        Path file = createCsv("Id;City;Population\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { CITY_COLUMN });

        assertArrayEquals(
                new String[] { "Id", "City", "Population" },
                sorter.getHeader());
    }

    // ----- Tests: Encapsulation -----

    @Test
    @DisplayName("Protect header from external modification")
    void protectHeaderFromExternalModification() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { CITY_COLUMN });

        String[] header = sorter.getHeader();
        header[0] = "Invalid";

        assertArrayEquals(
                new String[] { "Id", "City" },
                sorter.getHeader());
    }

    // ----- Tests: Directory Isolation -----

    @Test
    @DisplayName("Create a unique run directory for each sorter")
    void createUniqueRunDirectoryForEachSorter() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        Set<Path> runDirectories = new HashSet<>();

        for (int i = 0; i < SORTER_INSTANCE_COUNT; i++) {
            ExternalSort sorter = new ExternalSort(
                    file.toString(),
                    new String[] { CITY_COLUMN });

            assertTrue(runDirectories.add(sorter.getRunDir()));
        }
    }

    // ----- Tests: Fragment Management -----

    @Test
    @DisplayName("Avoid empty fragment when cache is full")
    void avoidEmptyFragmentWhenCacheIsFull() throws IOException {
        Path file = createCsv("Id\n3\n2\n1\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { ID_COLUMN },
                NUMERIC_MODE,
                SMALL_CACHE_CAPACITY);

        readOutputAfter(sorter::sort);

        try (var fragments = Files.list(sorter.getRunDir())) {
            assertEquals(
                    List.of("fragment_0_0.csv"),
                    fragments.map(Path::getFileName)
                            .map(Path::toString)
                            .toList());
        }
    }

    @Test
    @DisplayName("Delete intermediate fragments after sorting")
    void deleteIntermediateFragmentsAfterSorting() throws IOException {
        Path file = createCsv("Id\n7\n6\n5\n4\n3\n2\n1\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { ID_COLUMN },
                NUMERIC_MODE,
                SMALL_CACHE_CAPACITY);

        readOutputAfter(sorter::sort);

        try (var fragments = Files.list(sorter.getRunDir())) {
            assertEquals(
                    List.of("fragment_2_0.csv"),
                    fragments.map(Path::getFileName)
                            .map(Path::toString)
                            .toList());
        }
    }
}
