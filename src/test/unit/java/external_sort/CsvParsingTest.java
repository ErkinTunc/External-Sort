package external_sort;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CSV Parsing")
class CsvParsingTest {

    // --------------- Tests: Basic CSV Parsing ---------------

    @Test
    @DisplayName("Parse standard CSV line")
    void parseStandardCsvLine() {
        String csvLine = "1;Paris;200";

        String[] expectedFields = { "1", "Paris", "200" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    @Test
    @DisplayName("Parse single field")
    void parseSingleField() {
        String csvLine = "Paris";

        String[] expectedFields = { "Paris" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    @Test
    @DisplayName("Parse empty line")
    void parseEmptyLine() {
        String csvLine = "";

        String[] expectedFields = { "" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    // --------------- Tests: Empty Field Preservation ---------------

    @Test
    @DisplayName("Preserve empty fields")
    void preserveEmptyFields() {
        String csvLine = "1;;200";

        String[] expectedFields = { "1", "", "200" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    @Test
    @DisplayName("Preserve leading empty field")
    void preserveLeadingEmptyField() {
        String csvLine = ";Paris;200";

        String[] expectedFields = { "", "Paris", "200" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    @Test
    @DisplayName("Preserve trailing empty field")
    void preserveTrailingEmptyField() {
        String csvLine = "1;Paris;";

        String[] expectedFields = { "1", "Paris", "" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    // --------------- Tests: Input Normalization ---------------

    @Test
    @DisplayName("Remove whitespace around fields")
    void removeWhitespaceAroundFields() {
        String csvLine = " 1 ; Paris ; 200 ";

        String[] expectedFields = { "1", "Paris", "200" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    @Test
    @DisplayName("Preserve whitespace inside fields")
    void preserveWhitespaceInsideFields() {
        String csvLine = "1;New York;200";

        String[] expectedFields = { "1", "New York", "200" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }

    @Test
    @DisplayName("Normalize whitespace-only field")
    void normalizeWhitespaceOnlyField() {
        String csvLine = "1;   ;200";

        String[] expectedFields = { "1", "", "200" };

        assertArrayEquals(expectedFields, ExternalSort.parseCsvLine(csvLine));
    }
}