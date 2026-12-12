package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComparatorColumnPriorityTest {

    private Comparateur comparateur;

    // ---------- Setup -----------

    @BeforeEach
    void setUp() {
        comparateur = new Comparateur(new int[] { 0 });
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
