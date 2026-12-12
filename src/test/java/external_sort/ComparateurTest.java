package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComparateurTest {

    private Comparateur comparateur;

    // ---------- Setup -----------

    @BeforeEach
    void setUp() {
        comparateur = new Comparateur(new int[] { 0 });
    }

    // ---------- Tests: Constructor Validation -----------

    @Test
    void rejectNullIndices() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(
                null,
                new Comparateur.Type[] { Comparateur.Type.AUTO }));
    }

    @Test
    void rejectNullTypes() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(new int[] { 0 }, null));
    }

    @Test
    void rejectFewerTypesThanIndices() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(
                new int[] { 0, 1 },
                new Comparateur.Type[] { Comparateur.Type.AUTO }));
    }

    @Test
    void rejectMoreTypesThanIndices() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] {
                        Comparateur.Type.AUTO,
                        Comparateur.Type.TXT
                }));
    }

    @Test
    void acceptMatchingIndicesAndTypes() {
        assertDoesNotThrow(() -> new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.AUTO }));
    }

    @Test
    void acceptEmptyConfiguration() {
        assertDoesNotThrow(() -> new Comparateur(
                new int[] {},
                new Comparateur.Type[] {}));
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

    // ---------- Tests: Missing Values -----------

    @Test
    void compareEmptyValueBeforeNonEmptyValue() {
        String[] first = { "" };
        String[] second = { "10" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareNonEmptyValueBeforeEmptyValue() {
        String[] first = { "10" };
        String[] second = { "" };

        assertTrue(comparateur.compare(first, second) > 0);
    }

    @Test
    void compareTwoEmptyValues() {
        String[] first = { "" };
        String[] second = { "" };

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void compareNullValueBeforeNonNullValue() {
        String[] first = { null };
        String[] second = { "10" };

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareNonNullValueBeforeNullValue() {
        String[] first = { "10" };
        String[] second = { null };

        assertTrue(comparateur.compare(first, second) > 0);
    }

    @Test
    void compareNullAndEmptyValues() {
        String[] first = { null };
        String[] second = { "" };

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void compareTwoNullValues() {
        String[] first = { null };
        String[] second = { null };

        assertEquals(0, comparateur.compare(first, second));
    }

    // ---------- Tests: Input Normalization -----------

    @Test
    void ignoreWhitespaceAroundNumericValues() {
        String[] first = { " 10 " };
        String[] second = { "10" };

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void ignoreWhitespaceAroundTextValues() {
        String[] first = { " Paris " };
        String[] second = { "Paris" };

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void treatWhitespaceAsEmptyValue() {
        String[] first = { "   " };
        String[] second = { "" };

        assertEquals(0, comparateur.compare(first, second));
    }

    // ---------- Tests: Column Priority -----------

    @Test
    void prioritizeFirstColumn() {
        Comparateur multiComparateur = new Comparateur(new int[] { 0, 1 });

        String[] first = { "Clermont", "200" };
        String[] second = { "Paris", "100" };

        assertTrue(multiComparateur.compare(first, second) < 0);
    }

    @Test
    void compareSecondColumnWhenFirstIsEqual() {
        Comparateur multiComparateur = new Comparateur(new int[] { 0, 1 });

        String[] first = { "Paris", "100" };
        String[] second = { "Paris", "200" };

        assertTrue(multiComparateur.compare(first, second) < 0);
    }

    @Test
    void compareGreaterValueInSecondColumn() {
        Comparateur multiComparateur = new Comparateur(new int[] { 0, 1 });

        String[] first = { "Paris", "200" };
        String[] second = { "Paris", "100" };

        assertTrue(multiComparateur.compare(first, second) > 0);
    }

    @Test
    void compareEqualRows() {
        Comparateur multiComparateur = new Comparateur(new int[] { 0, 1 });

        String[] first = { "Paris", "100" };
        String[] second = { "Paris", "100" };

        assertEquals(0, multiComparateur.compare(first, second));
    }

    @Test
    void respectConfiguredColumnOrder() {
        Comparateur multiComparateur = new Comparateur(new int[] { 1, 0 });

        String[] first = { "Paris", "100" };
        String[] second = { "Clermont", "200" };

        assertTrue(multiComparateur.compare(first, second) < 0);
    }

    @Test
    void ignoreUnselectedColumns() {
        String[] first = { "Paris", "100" };
        String[] second = { "Paris", "200" };

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void continueWhenFirstColumnIsEmpty() {
        Comparateur multiComparateur = new Comparateur(new int[] { 0, 1 });

        String[] first = { "", "100" };
        String[] second = { "", "200" };

        assertTrue(multiComparateur.compare(first, second) < 0);
    }

}