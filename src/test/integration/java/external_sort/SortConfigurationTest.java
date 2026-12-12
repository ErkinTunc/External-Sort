package external_sort;

import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SortConfigurationTest extends TriExterneTestSupport {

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

    @Test
    void initializeExplicitAutoMode() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City" },
                "AUTO");

        assertEquals(
                Comparateur.Type.AUTO,
                sorter.comparateur.types[0]);
    }

    @Test
    void ignoreEmptyComparisonTypes() throws IOException {
        Path file = createCsv("City;Population\nParis;200\n");

        TriExterne sorter = new TriExterne(
                file.toString(),
                new String[] { "City", "Population" },
                "TXT; ;NUM");

        Comparateur.Type[] expected = {
                Comparateur.Type.TXT,
                Comparateur.Type.NUM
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

        assertThrowsExactly(RuntimeException.class, () -> new TriExterne(file.toString(), new String[] { "Country" }));
    }

    @Test
    void rejectUnknownSecondaryColumn() throws IOException {
        Path file = createCsv("Id;City;Population\n1;Paris;200\n");

        assertThrowsExactly(RuntimeException.class, () -> new TriExterne(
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
}
