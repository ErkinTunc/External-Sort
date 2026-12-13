package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Values")
class ComparatorValuesTest {

    // --------------- Constants ---------------

    private static final int FIRST_COLUMN_INDEX = 0;

    // --------------- Fields ---------------

    private Comparateur comparator;

    // --------------- Setup ---------------

    @BeforeEach
    void setUp() {
        comparator = new Comparateur(
                new int[] { FIRST_COLUMN_INDEX });
    }

    // --------------- Tests: Empty Values ---------------

    @Test
    @DisplayName("Order empty value before non-empty value")
    void compareEmptyValueBeforeNonEmptyValue() {
        String[] firstTuple = { "" };
        String[] secondTuple = { "10" };

        assertTrue(comparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Order non-empty value after empty value")
    void compareNonEmptyValueBeforeEmptyValue() {
        String[] firstTuple = { "10" };
        String[] secondTuple = { "" };

        assertTrue(comparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare two empty values")
    void compareTwoEmptyValues() {
        String[] firstTuple = { "" };
        String[] secondTuple = { "" };

        assertEquals(0, comparator.compare(firstTuple, secondTuple));
    }

    // --------------- Tests: Null Values ---------------

    @Test
    @DisplayName("Order null value before non-null value")
    void compareNullValueBeforeNonNullValue() {
        String[] firstTuple = { null };
        String[] secondTuple = { "10" };

        assertTrue(comparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Order non-null value after null value")
    void compareNonNullValueBeforeNullValue() {
        String[] firstTuple = { "10" };
        String[] secondTuple = { null };

        assertTrue(comparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare null and empty values")
    void compareNullAndEmptyValues() {
        String[] firstTuple = { null };
        String[] secondTuple = { "" };

        assertEquals(0, comparator.compare(firstTuple, secondTuple));
    }

    @Test
    @DisplayName("Compare two null values")
    void compareTwoNullValues() {
        String[] firstTuple = { null };
        String[] secondTuple = { null };

        assertEquals(0, comparator.compare(firstTuple, secondTuple));
    }

    // --------------- Tests: Input Normalization ---------------

    @Test
    @DisplayName("Ignore whitespace around numeric values")
    void ignoreWhitespaceAroundNumericValues() {
        String[] firstTuple = { " 10 " };
        String[] secondTuple = { "10" };

        assertEquals(0, comparator.compare(firstTuple, secondTuple));
    }

    @Test
    @DisplayName("Ignore whitespace around text values")
    void ignoreWhitespaceAroundTextValues() {
        String[] firstTuple = { " Paris " };
        String[] secondTuple = { "Paris" };

        assertEquals(0, comparator.compare(firstTuple, secondTuple));
    }

    @Test
    @DisplayName("Treat whitespace as empty value")
    void treatWhitespaceAsEmptyValue() {
        String[] firstTuple = { "   " };
        String[] secondTuple = { "" };

        assertEquals(0, comparator.compare(firstTuple, secondTuple));
    }
}