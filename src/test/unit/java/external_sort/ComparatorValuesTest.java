package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Values")
class ComparatorValuesTest {

    // ----- Fields -----

    private Comparateur comparator;

    // ----- Setup -----

    @BeforeEach
    void setUp() {
        comparator = new Comparateur(new int[] { 0 });
    }

    // ----- Tests: Missing Values -----

    @Test
    @DisplayName("Order empty value before non-empty value")
    void compareEmptyValueBeforeNonEmptyValue() {
        String[] first = { "" };
        String[] second = { "10" };

        assertTrue(comparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Order non-empty value after empty value")
    void compareNonEmptyValueBeforeEmptyValue() {
        String[] first = { "10" };
        String[] second = { "" };

        assertTrue(comparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare two empty values")
    void compareTwoEmptyValues() {
        String[] first = { "" };
        String[] second = { "" };

        assertEquals(0, comparator.compare(first, second));
    }

    @Test
    @DisplayName("Order null value before non-null value")
    void compareNullValueBeforeNonNullValue() {
        String[] first = { null };
        String[] second = { "10" };

        assertTrue(comparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Order non-null value after null value")
    void compareNonNullValueBeforeNullValue() {
        String[] first = { "10" };
        String[] second = { null };

        assertTrue(comparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare null and empty values")
    void compareNullAndEmptyValues() {
        String[] first = { null };
        String[] second = { "" };

        assertEquals(0, comparator.compare(first, second));
    }

    @Test
    @DisplayName("Compare two null values")
    void compareTwoNullValues() {
        String[] first = { null };
        String[] second = { null };

        assertEquals(0, comparator.compare(first, second));
    }

    // ----- Tests: Input Normalization -----

    @Test
    @DisplayName("Ignore whitespace around numeric values")
    void ignoreWhitespaceAroundNumericValues() {
        String[] first = { " 10 " };
        String[] second = { "10" };

        assertEquals(0, comparator.compare(first, second));
    }

    @Test
    @DisplayName("Ignore whitespace around text values")
    void ignoreWhitespaceAroundTextValues() {
        String[] first = { " Paris " };
        String[] second = { "Paris" };

        assertEquals(0, comparator.compare(first, second));
    }

    @Test
    @DisplayName("Treat whitespace as empty value")
    void treatWhitespaceAsEmptyValue() {
        String[] first = { "   " };
        String[] second = { "" };

        assertEquals(0, comparator.compare(first, second));
    }
}
