
package external_sort;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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

    // ---------- Helpers -----------

    private Path createCsv(String content) throws IOException {
        Path file = tempDir.resolve("input.csv");
        return Files.writeString(file, content);
    }

}
