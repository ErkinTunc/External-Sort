package external_sort;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CsvParsingTest {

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
}
