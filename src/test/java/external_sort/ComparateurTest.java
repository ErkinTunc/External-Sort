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

    // ---------- Tests: Boundary Cases -----------

    @Test
    void compareLongNumericValues() {
        String[] first = { "3000000000" };
        String[] second = { "4000000000" };

        assertTrue(comparateur.compare(first, second) < 0);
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

}