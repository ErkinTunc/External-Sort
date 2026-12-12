package external_sort.integration;

import external_sort.TriExterne;
import external_sort.TriExterneTestSupport;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SortingBehaviorTest extends TriExterneTestSupport {

    // ---------- Tests: Sorting Behavior -----------

    @Test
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
                file, new String[] { "Population" }, "NUM"));
    }

    @Test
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

        assertEquals(expected, sortCsv(
                file, new String[] { "City" }, "TXT"));
    }

    @Test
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
                new String[] { "City", "Population" },
                "TXT;NUM"));
    }

    @Test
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

        assertEquals(expected, sortCsv(
                file, new String[] { "City" }, "TXT"));
    }

    @Test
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

        assertEquals(expected, sortCsv(
                file, new String[] { "City" }, "TXT"));
    }

    // ---------- Tests: File Handling -----------

    @Test
    void produceNoOutputForHeaderOnlyFile() throws IOException {
        Path file = createCsv("Id;City\n");

        List<String> result = sortCsv(
                file, new String[] { "Id" }, "NUM");

        assertNull(result);
    }

    @Test
    void preserveOriginalInputFile() throws IOException {
        String content = "Id;City\n" +
                "2;Paris\n" +
                "1;Lyon\n";

        Path file = createCsv(content);

        sortCsv(file, new String[] { "Id" }, "NUM");

        assertEquals(content, Files.readString(file));
    }

    @Test
    void preserveEmptyFieldsInSortedOutput() throws IOException {
        Path file = createCsv(
                "Id;City;Population\n" +
                        "2;Paris;\n" +
                        "1;;100\n");

        List<String> expected = List.of(
                "Id;City;Population",
                "1;;100",
                "2;Paris;");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM"));
    }

    @Test
    void replaceExistingOutputFile() throws IOException {
        Path file = createCsv(
                "Id\n" +
                        "2\n" +
                        "1\n");

        List<String> result = readOutputAfter(() -> {
            Path output = Path.of("output", "sorted.csv");

            Files.createDirectories(output.getParent());
            Files.writeString(output, "old content");

            TriExterne sorter = new TriExterne(
                    file.toString(),
                    new String[] { "Id" },
                    "NUM");

            sorter.trier();
        });

        List<String> expected = List.of(
                "Id",
                "1",
                "2");

        assertEquals(expected, result);
    }
}
