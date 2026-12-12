package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComparatorValuesTest {

    private Comparateur comparateur;

    // ---------- Setup -----------

    @BeforeEach
    void setUp() {
        comparateur = new Comparateur(new int[] { 0 });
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
