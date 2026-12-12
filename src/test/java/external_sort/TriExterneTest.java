
package external_sort;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.nio.file.StandardCopyOption;

import static org.junit.jupiter.api.Assertions.*;

class TriExterneTest {

    // ---------- Setup -----------

    @TempDir
    Path tempDir;

    // ---------- Tests: CSV Parsing -----------

    @Test
    void parseStandardCsvLine() {
        String line = "1;Paris;200";

        String[] expected = { "1", "Paris", "200" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    @Test
    void parseSingleField() {
        String line = "Paris";

        String[] expected = { "Paris" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    @Test
    void preserveEmptyFields() {
        String line = "1;;200";

        String[] expected = { "1", "", "200" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    @Test
    void preserveLeadingEmptyField() {
        String line = ";Paris;200";

        String[] expected = { "", "Paris", "200" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    @Test
    void preserveTrailingEmptyField() {
        String line = "1;Paris;";

        String[] expected = { "1", "Paris", "" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    @Test
    void parseEmptyLine() {
        String line = "";

        String[] expected = { "" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    // ---------- Tests: Input Normalization -----------

    @Test
    void removeWhitespaceAroundFields() {
        String line = " 1 ; Paris ; 200 ";

        String[] expected = { "1", "Paris", "200" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    @Test
    void preserveWhitespaceInsideFields() {
        String line = "1;New York;200";

        String[] expected = { "1", "New York", "200" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    @Test
    void normalizeWhitespaceOnlyField() {
        String line = "1;   ;200";

        String[] expected = { "1", "", "200" };

        assertArrayEquals(expected, TriExterne.nupletDepuis(line));
    }

    // ---------- Tests: Constructor Initialization -----------

    @Test
    void initializeHeaderFromCsvFile() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City" });

        String[] expected = { "Id", "City", "Population" };

        assertArrayEquals(expected, sorter.entete);
    }

    @Test
    void preserveInputFilePath() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City" });

        assertEquals(file.toString(), sorter.path);
    }

    @Test
    void initializeCacheWithCorrectDimensions() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City" });

        assertEquals(TriExterne.M, sorter.cache.length);
        assertEquals(3, sorter.cache[0].length);
    }

    @Test
    void resolveColumnIndicesInRequestedOrder() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "Population", "City" });

        int[] expected = { 2, 1 };

        assertArrayEquals(expected, sorter.comparateur.indices);
    }

    @Test
    void useAutoModeByDefault() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City", "Population" });

        Comparateur.Type[] expected = {
                Comparateur.Type.AUTO,
                Comparateur.Type.AUTO
        };

        assertArrayEquals(expected, sorter.comparateur.types);
    }

    @Test
    void initializeExplicitComparisonModes() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City", "Population" },
                "TXT;NUM");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.comparateur.types);
    }

    @Test
    void normalizeComparisonModeNames() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City", "Population" },
                " txt ; num ");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
        };

        assertArrayEquals(expected, sorter.comparateur.types);
    }

    @Test
    void useAutoModeForBlankConfiguration() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City" },
                "   ");

        Comparateur.Type[] expected = {
                Comparateur.Type.AUTO
        };

        assertArrayEquals(expected, sorter.comparateur.types);
    }

    // ---------- Tests: Input Validation -----------

    @Test
    void rejectMissingCsvFile() {
        Path file = tempDir.resolve("missing.csv");

        assertThrows(FileNotFoundException.class, () -> new TriExterne(file.toString(), new String[] { "City" }));
    }

    @Test
    void rejectEmptyCsvFile() throws IOException {
        Path file = createCsv("");

        assertThrows(IOException.class, () -> new TriExterne(file.toString(), new String[] { "City" }));
    }

    @Test
    void rejectUnknownColumn() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(RuntimeException.class, () -> new TriExterne(file.toString(), new String[] { "Country" }));
    }

    @Test
    void rejectUnknownSecondaryColumn() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(RuntimeException.class, () -> new TriExterne(
                file.toString(),
                new String[] { "City", "Country" }));
    }

    @Test
    void rejectFewerTypesThanColumns() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(IllegalArgumentException.class, () -> new TriExterne(
                file.toString(),
                new String[] { "City", "Population" },
                "TXT"));
    }

    @Test
    void rejectMoreTypesThanColumns() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(IllegalArgumentException.class, () -> new TriExterne(
                file.toString(),
                new String[] { "City" },
                "TXT;NUM"));
    }

    @Test
    void rejectUnknownComparisonType() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrows(IllegalArgumentException.class, () -> new TriExterne(
                file.toString(),
                new String[] { "City" },
                "INVALID"));
    }

    @Test
    void acceptCsvContainingOnlyHeader() throws IOException {
        Path file = createCsv("Id;City;Population\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City" });

        assertArrayEquals(
                new String[] { "Id", "City", "Population" },
                sorter.entete);
    }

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

    // ---------- Helpers -----------

    private Path createCsv(String content) throws IOException {
        Path file = tempDir.resolve("input.csv");
        return Files.writeString(file, content);
    }

    // ---------- Helpers -----------

    private Path createCsv(String content) throws IOException {
        Path file = tempDir.resolve("input.csv");
        return Files.writeString(file, content);
    }

    private List<String> sortCsv(
            Path file, String[] columns, String types)
            throws IOException {

        Path output = Path.of("output", "sorted.csv");
        Path backup = tempDir.resolve("backup.csv");

        boolean existingOutput = Files.exists(output);

        if (existingOutput) {
            Files.move(output, backup);
        }

        try {
            TriExterne sorter = new TriExterne(
                    file.toString(), columns, types);

            sorter.trier();

            return Files.readAllLines(output);
        } finally {
            if (existingOutput) {
                Files.move(backup, output,
                        StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.deleteIfExists(output);
            }
        }
    }

}
