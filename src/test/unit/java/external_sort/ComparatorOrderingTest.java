package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComparatorOrderingTest {

    private Comparateur comparateur;

    // ---------- Setup -----------

    @BeforeEach
    void setUp() {
        comparateur = new Comparateur(new int[] { 0 });
    }

    // ---------- Tests: Ordering Behavior -----------

    @Test
    void compareSmallerNumericValue() {
        String[] first = { "2" };
        String[] second = { "10" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareGreaterNumericValue() {
        String[] first = { "10" };
        String[] second = { "2" };

        assertTrue(comparateur.compare(first, second) > 0);
    }

    @Test
    void compareEqualNumericValues() {
        String[] first = { "10" };
        String[] second = { "10" };

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void compareTextValues() {
        String[] first = { "Clermont" };
        String[] second = { "Paris" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    // ---------- Tests: Comparison Modes -----------

    @Test
    void compareNumericStringsAsText() {
        Comparateur textComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.TXT });

        String[] first = { "10" };
        String[] second = { "2" };

        assertTrue(textComparateur.compare(first, second) < 0);
    }

    @Test
    void compareValuesInNumericMode() {
        Comparateur numericComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        String[] first = { "2" };
        String[] second = { "10" };

        assertTrue(numericComparateur.compare(first, second) < 0);
    }

    @Test
    void compareGreaterValueInNumericMode() {
        Comparateur numericComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        String[] first = { "10" };
        String[] second = { "2" };

        assertTrue(numericComparateur.compare(first, second) > 0);
    }

    @Test
    void compareEquivalentNumericValues() {
        Comparateur numericComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        String[] first = { "02" };
        String[] second = { "2" };

        assertEquals(0, numericComparateur.compare(first, second));
    }

    @Test
    void fallbackWhenSecondValueIsNotNumeric() {
        Comparateur numericComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        String[] first = { "2" };
        String[] second = { "10a" };

        assertTrue(numericComparateur.compare(first, second) > 0);
    }

    @Test
    void fallbackWhenFirstValueIsNotNumeric() {
        Comparateur numericComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        String[] first = { "10a" };
        String[] second = { "2" };

        assertTrue(numericComparateur.compare(first, second) < 0);
    }

    @Test
    void compareMixedValuesInAutoMode() {
        String[] first = { "2" };
        String[] second = { "10a" };

        assertTrue(comparateur.compare(first, second) > 0);
    }

    @Test
    void compareReversedMixedValuesInAutoMode() {
        String[] first = { "10a" };
        String[] second = { "2" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareEqualValuesInTextMode() {
        Comparateur textComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.TXT });

        String[] first = { "Paris" };
        String[] second = { "Paris" };

        assertEquals(0, textComparateur.compare(first, second));
    }

    // ---------- Tests: Boundary Cases -----------

    @Test
    void compareLongNumericValues() {
        String[] first = { "3000000000" };
        String[] second = { "4000000000" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareZeroValues() {
        String[] first = { "0" };
        String[] second = { "00" };

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void compareUpperDigitBoundary() {
        String[] first = { "9" };
        String[] second = { "10" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareCharacterBelowDigitRange() {
        String[] first = { "/2" };
        String[] second = { "10" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareCharacterAboveDigitRange() {
        String[] first = { "9:" };
        String[] second = { "10" };

        assertTrue(comparateur.compare(first, second) > 0);
    }

    @Test
    void compareMaximumLongValue() {
        String[] first = { "9223372036854775807" };
        String[] second = { "99" };

        assertTrue(comparateur.compare(first, second) > 0);
    }

    @Test
    void compareWithoutSelectedColumns() {
        Comparateur emptyComparateur = new Comparateur(new int[] {});

        String[] first = { "Paris" };
        String[] second = { "Clermont" };

        assertEquals(0, emptyComparateur.compare(first, second));
    }

    // ----- Tests: Comparator Contract -----

    @Test
    @DisplayName("Preserve transitivity in AUTO mode")
    void preserveTransitivityInAutoMode() {
        String[] first = { "2" };
        String[] second = { "10" };
        String[] third = { "1a" };

        assertTrue(comparateur.compare(first, second) < 0);
        assertTrue(comparateur.compare(second, third) < 0);
        assertTrue(comparateur.compare(first, third) < 0);
    }

    @Test
    @DisplayName("Preserve transitivity in NUM mode")
    void preserveTransitivityInNumericMode() {
        Comparateur numericComparateur = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        String[] first = { "2" };
        String[] second = { "10" };
        String[] third = { "1a" };

        assertTrue(numericComparateur.compare(first, second) < 0);
        assertTrue(numericComparateur.compare(second, third) < 0);
        assertTrue(numericComparateur.compare(first, third) < 0);
    }
}
