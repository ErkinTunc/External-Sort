package external_sort;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CSV Parsing")
class CsvParsingTest {

    // -------------- Tests: Basic CSV Parsing -----------------

    @Test
    @DisplayName("Parse standard CSV line")
    void parseStandardCsvLine() {
        String line = "1;Paris;200";

        String[] expected = { "1", "Paris", "200" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    @Test
    @DisplayName("Parse single field")
    void parseSingleField() {
        String line = "Paris";

        String[] expected = { "Paris" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    @Test
    @DisplayName("Parse empty line")
    void parseEmptyLine() {
        String line = "";

        String[] expected = { "" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    // -------------- Tests: Empty Field Preservation -----------------

    @Test
    @DisplayName("Preserve empty fields")
    void preserveEmptyFields() {
        String line = "1;;200";

        String[] expected = { "1", "", "200" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    @Test
    @DisplayName("Preserve leading empty field")
    void preserveLeadingEmptyField() {
        String line = ";Paris;200";

        String[] expected = { "", "Paris", "200" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    @Test
    @DisplayName("Preserve trailing empty field")
    void preserveTrailingEmptyField() {
        String line = "1;Paris;";

        String[] expected = { "1", "Paris", "" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    // -------------- Tests: Input Normalization -----------------

    @Test
    @DisplayName("Remove whitespace around fields")
    void removeWhitespaceAroundFields() {
        String line = " 1 ; Paris ; 200 ";

        String[] expected = { "1", "Paris", "200" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    @Test
    @DisplayName("Preserve whitespace inside fields")
    void preserveWhitespaceInsideFields() {
        String line = "1;New York;200";

        String[] expected = { "1", "New York", "200" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }

    @Test
    @DisplayName("Normalize whitespace-only field")
    void normalizeWhitespaceOnlyField() {
        String line = "1;   ;200";

        String[] expected = { "1", "", "200" };

        assertArrayEquals(expected, ExternalSort.parseCsvLine(line));
    }
}