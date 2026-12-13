package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Ordering")
class ComparatorOrderingTest {

    // ----- Fields -----

    private Comparateur autoComparator;
    private Comparateur numericComparator;
    private Comparateur textComparator;

    // ----- Setup -----

    @BeforeEach
    void setUp() {
        autoComparator = new Comparateur(new int[] { 0 });
        numericComparator = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });
        textComparator = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.TXT });
    }

    // ----- Tests: Ordering Behavior -----

    @Test
    @DisplayName("Compare smaller numeric value")
    void compareSmallerNumericValue() {
        String[] first = { "2" };
        String[] second = { "10" };

        assertTrue(autoComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Compare greater numeric value")
    void compareGreaterNumericValue() {
        String[] first = { "10" };
        String[] second = { "2" };

        assertTrue(autoComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare equal numeric values")
    void compareEqualNumericValues() {
        String[] first = { "10" };
        String[] second = { "10" };

        assertEquals(0, autoComparator.compare(first, second));
    }

    @Test
    @DisplayName("Compare text values")
    void compareTextValues() {
        String[] first = { "Clermont" };
        String[] second = { "Paris" };

        assertTrue(autoComparator.compare(first, second) < 0);
    }

    // ----- Tests: Comparison Modes -----

    @Test
    @DisplayName("Compare numeric strings as text")
    void compareNumericStringsAsText() {
        String[] first = { "10" };
        String[] second = { "2" };

        assertTrue(textComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Compare smaller value in NUM mode")
    void compareValuesInNumericMode() {
        String[] first = { "2" };
        String[] second = { "10" };

        assertTrue(numericComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Compare greater value in NUM mode")
    void compareGreaterValueInNumericMode() {
        String[] first = { "10" };
        String[] second = { "2" };

        assertTrue(numericComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare equivalent numeric values")
    void compareEquivalentNumericValues() {
        String[] first = { "02" };
        String[] second = { "2" };

        assertEquals(0, numericComparator.compare(first, second));
    }

    @Test
    @DisplayName("Compare equal values in TXT mode")
    void compareEqualValuesInTextMode() {
        String[] first = { "Paris" };
        String[] second = { "Paris" };

        assertEquals(0, textComparator.compare(first, second));
    }

    // ----- Tests: Mixed Value Ordering -----

    @Test
    @DisplayName("Order numeric values before text in NUM mode")
    void orderNumericBeforeTextInNumericMode() {
        String[] first = { "2" };
        String[] second = { "10a" };

        assertTrue(numericComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Order text values after numeric values in NUM mode")
    void orderTextAfterNumericInNumericMode() {
        String[] first = { "10a" };
        String[] second = { "2" };

        assertTrue(numericComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Order numeric values before text in AUTO mode")
    void compareMixedValuesInAutoMode() {
        String[] first = { "2" };
        String[] second = { "10a" };

        assertTrue(autoComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Order text values after numeric values in AUTO mode")
    void compareReversedMixedValuesInAutoMode() {
        String[] first = { "10a" };
        String[] second = { "2" };

        assertTrue(autoComparator.compare(first, second) > 0);
    }

    // ----- Tests: Boundary Cases -----

    @Test
    @DisplayName("Compare long numeric values")
    void compareLongNumericValues() {
        String[] first = { "3000000000" };
        String[] second = { "4000000000" };

        assertTrue(autoComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Compare equivalent zero values")
    void compareZeroValues() {
        String[] first = { "0" };
        String[] second = { "00" };

        assertEquals(0, autoComparator.compare(first, second));
    }

    @Test
    @DisplayName("Compare upper digit boundary")
    void compareUpperDigitBoundary() {
        String[] first = { "9" };
        String[] second = { "10" };

        assertTrue(autoComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Treat characters below digit range as text")
    void compareCharacterBelowDigitRange() {
        String[] first = { "/2" };
        String[] second = { "10" };

        assertTrue(autoComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Treat characters above digit range as text")
    void compareCharacterAboveDigitRange() {
        String[] first = { "9:" };
        String[] second = { "10" };

        assertTrue(autoComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare maximum long value")
    void compareMaximumLongValue() {
        String[] first = { "9223372036854775807" };
        String[] second = { "99" };

        assertTrue(autoComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare without selected columns")
    void compareWithoutSelectedColumns() {
        Comparateur emptyComparator = new Comparateur(new int[] {});

        String[] first = { "Paris" };
        String[] second = { "Clermont" };

        assertEquals(0, emptyComparator.compare(first, second));
    }

    // ----- Tests: Numeric Overflow -----

    @Test
    @DisplayName("Compare numeric values beyond long range")
    void compareNumericValuesBeyondLongRange() {
        String[] first = { "9223372036854775808" };
        String[] second = { "9223372036854775809" };

        assertTrue(autoComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Compare large numeric value with smaller value")
    void compareLargeNumericValueWithSmallerValue() {
        String[] first = { "99999999999999999999" };
        String[] second = { "10" };

        assertTrue(autoComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare equivalent numeric values beyond long range")
    void compareEquivalentNumericValuesBeyondLongRange() {
        String[] first = { "09223372036854775808" };
        String[] second = { "9223372036854775808" };

        assertEquals(0, autoComparator.compare(first, second));
    }

    // ----- Tests: Comparator Contract -----

    @Test
    @DisplayName("Preserve transitivity in AUTO mode")
    void preserveTransitivityInAutoMode() {
        String[] first = { "2" };
        String[] second = { "10" };
        String[] third = { "1a" };

        assertTrue(autoComparator.compare(first, second) < 0);
        assertTrue(autoComparator.compare(second, third) < 0);
        assertTrue(autoComparator.compare(first, third) < 0);
    }

    @Test
    @DisplayName("Preserve transitivity in NUM mode")
    void preserveTransitivityInNumericMode() {
        String[] first = { "2" };
        String[] second = { "10" };
        String[] third = { "1a" };

        assertTrue(numericComparator.compare(first, second) < 0);
        assertTrue(numericComparator.compare(second, third) < 0);
        assertTrue(numericComparator.compare(first, third) < 0);
    }
}
