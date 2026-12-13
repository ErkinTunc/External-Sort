package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Ordering")
class ComparatorOrderingTest {

    // --------------- Constants ---------------

    private static final int FIRST_COLUMN_INDEX = 0;

    private static final String MAX_LONG_VALUE = "9223372036854775807";

    private static final String VALUE_BEYOND_LONG_RANGE = "9223372036854775808";

    private static final String NEXT_VALUE_BEYOND_LONG_RANGE = "9223372036854775809";

    // --------------- Fields ---------------

    private Comparateur autoComparator;
    private Comparateur numericComparator;
    private Comparateur textComparator;

    // --------------- Setup ---------------

    @BeforeEach
    void setUp() {
        autoComparator = new Comparateur(
                new int[] { FIRST_COLUMN_INDEX });

        numericComparator = new Comparateur(
                new int[] { FIRST_COLUMN_INDEX },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        textComparator = new Comparateur(
                new int[] { FIRST_COLUMN_INDEX },
                new Comparateur.Type[] { Comparateur.Type.TXT });
    }

    // --------------- Tests: Ordering Behavior ---------------

    @Test
    @DisplayName("Compare smaller numeric value")
    void compareSmallerNumericValue() {
        String[] firstTuple = { "2" };
        String[] secondTuple = { "10" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Compare greater numeric value")
    void compareGreaterNumericValue() {
        String[] firstTuple = { "10" };
        String[] secondTuple = { "2" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare equal numeric values")
    void compareEqualNumericValues() {
        String[] firstTuple = { "10" };
        String[] secondTuple = { "10" };

        assertEquals(0, autoComparator.compare(firstTuple, secondTuple));
    }

    @Test
    @DisplayName("Compare text values")
    void compareTextValues() {
        String[] firstTuple = { "Clermont" };
        String[] secondTuple = { "Paris" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) < 0);
    }

    // --------------- Tests: Comparison Modes ---------------

    @Test
    @DisplayName("Compare numeric strings as text")
    void compareNumericStringsAsText() {
        String[] firstTuple = { "10" };
        String[] secondTuple = { "2" };

        assertTrue(textComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Compare smaller value in NUM mode")
    void compareValuesInNumericMode() {
        String[] firstTuple = { "2" };
        String[] secondTuple = { "10" };

        assertTrue(numericComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Compare greater value in NUM mode")
    void compareGreaterValueInNumericMode() {
        String[] firstTuple = { "10" };
        String[] secondTuple = { "2" };

        assertTrue(numericComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare equivalent numeric values")
    void compareEquivalentNumericValues() {
        String[] firstTuple = { "02" };
        String[] secondTuple = { "2" };

        assertEquals(0, numericComparator.compare(firstTuple, secondTuple));
    }

    @Test
    @DisplayName("Compare equal values in TXT mode")
    void compareEqualValuesInTextMode() {
        String[] firstTuple = { "Paris" };
        String[] secondTuple = { "Paris" };

        assertEquals(0, textComparator.compare(firstTuple, secondTuple));
    }

    // --------------- Tests: Mixed Value Ordering ---------------

    @Test
    @DisplayName("Order numeric values before text in NUM mode")
    void orderNumericBeforeTextInNumericMode() {
        String[] firstTuple = { "2" };
        String[] secondTuple = { "10a" };

        assertTrue(numericComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Order text values after numeric values in NUM mode")
    void orderTextAfterNumericInNumericMode() {
        String[] firstTuple = { "10a" };
        String[] secondTuple = { "2" };

        assertTrue(numericComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Order numeric values before text in AUTO mode")
    void compareMixedValuesInAutoMode() {
        String[] firstTuple = { "2" };
        String[] secondTuple = { "10a" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Order text values after numeric values in AUTO mode")
    void compareReversedMixedValuesInAutoMode() {
        String[] firstTuple = { "10a" };
        String[] secondTuple = { "2" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) > 0);
    }

    // --------------- Tests: Boundary Cases ---------------

    @Test
    @DisplayName("Compare long numeric values")
    void compareLongNumericValues() {
        String[] firstTuple = { "3000000000" };
        String[] secondTuple = { "4000000000" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Compare equivalent zero values")
    void compareZeroValues() {
        String[] firstTuple = { "0" };
        String[] secondTuple = { "00" };

        assertEquals(0, autoComparator.compare(firstTuple, secondTuple));
    }

    @Test
    @DisplayName("Compare upper digit boundary")
    void compareUpperDigitBoundary() {
        String[] firstTuple = { "9" };
        String[] secondTuple = { "10" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Treat characters below digit range as text")
    void compareCharacterBelowDigitRange() {
        String[] firstTuple = { "/2" };
        String[] secondTuple = { "10" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Treat characters above digit range as text")
    void compareCharacterAboveDigitRange() {
        String[] firstTuple = { "9:" };
        String[] secondTuple = { "10" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare maximum long value")
    void compareMaximumLongValue() {
        String[] firstTuple = { MAX_LONG_VALUE };
        String[] secondTuple = { "99" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare without selected columns")
    void compareWithoutSelectedColumns() {
        Comparateur emptyComparator = new Comparateur(new int[] {});

        String[] firstTuple = { "Paris" };
        String[] secondTuple = { "Clermont" };

        assertEquals(0, emptyComparator.compare(firstTuple, secondTuple));
    }

    // --------------- Tests: Numeric Overflow ---------------

    @Test
    @DisplayName("Compare numeric values beyond long range")
    void compareNumericValuesBeyondLongRange() {
        String[] firstTuple = { VALUE_BEYOND_LONG_RANGE };
        String[] secondTuple = { NEXT_VALUE_BEYOND_LONG_RANGE };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Compare large numeric value with smaller value")
    void compareLargeNumericValueWithSmallerValue() {
        String[] firstTuple = { "99999999999999999999" };
        String[] secondTuple = { "10" };

        assertTrue(autoComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare equivalent numeric values beyond long range")
    void compareEquivalentNumericValuesBeyondLongRange() {
        String[] firstTuple = { "09223372036854775808" };
        String[] secondTuple = { VALUE_BEYOND_LONG_RANGE };

        assertEquals(0, autoComparator.compare(firstTuple, secondTuple));
    }

    // --------------- Tests: Comparator Contract ---------------

    @Test
    @DisplayName("Preserve transitivity in AUTO mode")
    void preserveTransitivityInAutoMode() {
        assertTransitiveOrdering(autoComparator);
    }

    @Test
    @DisplayName("Preserve transitivity in NUM mode")
    void preserveTransitivityInNumericMode() {
        assertTransitiveOrdering(numericComparator);
    }

    // --------------- Helpers ---------------

    /**
     * Verifies transitive ordering for a mixed sequence of numeric
     * and text values that previously caused inconsistent comparisons.
     * If the first tuple precedes the second and the second precedes
     * the third, the first must also precede the third.
     *
     * @param comparator comparator configured for numeric or automatic mode
     */
    private void assertTransitiveOrdering(Comparateur comparator) {
        String[] firstTuple = { "2" };
        String[] secondTuple = { "10" };
        String[] thirdTuple = { "1a" };

        assertTrue(comparator.compare(firstTuple, secondTuple) < 0);
        assertTrue(comparator.compare(secondTuple, thirdTuple) < 0);
        assertTrue(comparator.compare(firstTuple, thirdTuple) < 0);
    }
}