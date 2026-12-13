package external_sort.integration;

import external_sort.ExternalSort;
import external_sort.ExternalSortTestSupport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@DisplayName("External Sort Behavior")
class SortingBehaviorTest extends ExternalSortTestSupport {

    // --------------- Constants ---------------

    private static final String OLD_OUTPUT_CONTENT = "old content";

    private static final String UNSORTED_ID_CSV = "Id\n" +
            "2\n" +
            "1\n";

    // --------------- Tests: Sorting Behavior ---------------

    @Test
    @DisplayName("Sort by numeric column")
    void sortByNumericColumn() throws IOException {
        Path file = createCsv(
                "Id;City;Population\n" +
                        "1;Paris;200\n" +
                        "2;Lyon;10\n" +
                        "3;Nice;100\n");

        List<String> expected = List.of(
                "Id;City;Population",
                "2;Lyon;10",
                "3;Nice;100",
                "1;Paris;200");

        assertEquals(expected, sortCsv(
                file,
                new String[] { POPULATION_COLUMN },
                NUMERIC_MODE));
    }

    @Test
    @DisplayName("Sort by text column")
    void sortByTextColumn() throws IOException {
        Path file = createCsv(
                "Id;City;Population\n" +
                        "1;Paris;200\n" +
                        "2;Nice;100\n" +
                        "3;Lyon;50\n");

        List<String> expected = List.of(
                "Id;City;Population",
                "3;Lyon;50",
                "2;Nice;100",
                "1;Paris;200");

        assertEquals(expected, sortByCity(file));
    }

    @Test
    @DisplayName("Sort by multiple columns")
    void sortByMultipleColumns() throws IOException {
        Path file = createCsv(
                "Id;City;Population\n" +
                        "1;Paris;200\n" +
                        "2;Lyon;300\n" +
                        "3;Paris;100\n" +
                        "4;Lyon;50\n");

        List<String> expected = List.of(
                "Id;City;Population",
                "4;Lyon;50",
                "2;Lyon;300",
                "3;Paris;100",
                "1;Paris;200");

        assertEquals(expected, sortCsv(
                file,
                new String[] { CITY_COLUMN, POPULATION_COLUMN },
                TEXT_NUMERIC_MODES));
    }

    // --------------- Tests: Row Preservation ---------------

    @Test
    @DisplayName("Preserve duplicate rows")
    void preserveDuplicateRows() throws IOException {
        Path file = createCsv(
                "Id;City\n" +
                        "1;Paris\n" +
                        "2;Lyon\n" +
                        "1;Paris\n");

        List<String> expected = List.of(
                "Id;City",
                "2;Lyon",
                "1;Paris",
                "1;Paris");

        assertEquals(expected, sortByCity(file));
    }

    @Test
    @DisplayName("Preserve order of an already sorted file")
    void sortAlreadySortedFile() throws IOException {
        Path file = createCsv(
                "Id;City\n" +
                        "1;Lyon\n" +
                        "2;Nice\n" +
                        "3;Paris\n");

        List<String> expected = List.of(
                "Id;City",
                "1;Lyon",
                "2;Nice",
                "3;Paris");

        assertEquals(expected, sortByCity(file));
    }

    @Test
    @DisplayName("Preserve empty fields in sorted output")
    void preserveEmptyFieldsInSortedOutput() throws IOException {
        Path file = createCsv(
                "Id;City;Population\n" +
                        "2;Paris;\n" +
                        "1;;100\n");

        List<String> expected = List.of(
                "Id;City;Population",
                "1;;100",
                "2;Paris;");

        assertEquals(expected, sortById(file));
    }

    // --------------- Tests: File Handling ---------------

    @Test
    @DisplayName("Produce no output for a header-only file")
    void produceNoOutputForHeaderOnlyFile() throws IOException {
        Path file = createCsv("Id;City\n");

        List<String> result = sortById(file);

        assertNull(result);
    }

    @Test
    @DisplayName("Preserve original input file")
    void preserveOriginalInputFile() throws IOException {
        String content = "Id;City\n" +
                "2;Paris\n" +
                "1;Lyon\n";

        Path file = createCsv(content);

        sortById(file);

        assertEquals(content, Files.readString(file));
    }

    @Test
    @DisplayName("Replace existing output file")
    void replaceExistingOutputFile() throws IOException {
        Path file = createCsv(UNSORTED_ID_CSV);

        List<String> result = readOutputAfter(() -> {
            Path output = OUTPUT_FILE;

            Files.createDirectories(output.getParent());
            Files.writeString(output, OLD_OUTPUT_CONTENT);

            ExternalSort sorter = new ExternalSort(
                    file.toString(),
                    new String[] { ID_COLUMN },
                    NUMERIC_MODE);

            sorter.sort();
        });

        List<String> expected = List.of(
                "Id",
                "1",
                "2");

        assertEquals(expected, result);
    }

    @Test
    @DisplayName("Create output directory when missing")
    void createOutputDirectoryWhenMissing() throws IOException {
        Path file = createCsv(UNSORTED_ID_CSV);

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { ID_COLUMN },
                NUMERIC_MODE);

        Path outputDirectory = OUTPUT_FILE.getParent();

        List<String> result = readOutputAfter(() -> {
            try {
                Files.deleteIfExists(outputDirectory);
            } catch (DirectoryNotEmptyException e) {
                assumeTrue(false, "Output directory contains unrelated files");
            }

            try {
                sorter.sort();

                assertTrue(Files.isDirectory(outputDirectory));
                assertTrue(Files.exists(OUTPUT_FILE));
            } finally {
                Files.createDirectories(outputDirectory);
            }
        });

        List<String> expected = List.of(
                "Id",
                "1",
                "2");

        assertEquals(expected, result);
    }

    // --------------- Helpers ---------------

    private List<String> sortById(Path file) throws IOException {
        return sortCsv(
                file,
                new String[] { ID_COLUMN },
                NUMERIC_MODE);
    }

    private List<String> sortByCity(Path file) throws IOException {
        return sortCsv(
                file,
                new String[] { CITY_COLUMN },
                TEXT_MODE);
    }
}