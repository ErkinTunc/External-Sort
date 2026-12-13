package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Column Priority")
class ComparatorColumnPriorityTest {

    // ----- Fields -----

    private Comparateur singleColumnComparator;
    private Comparateur multiColumnComparator;

    // ----- Setup -----

    @BeforeEach
    void setUp() {
        singleColumnComparator = new Comparateur(new int[] { 0 });
        multiColumnComparator = new Comparateur(new int[] { 0, 1 });
    }

    // ----- Tests: Column Priority -----

    @Test
    @DisplayName("Prioritize first column")
    void prioritizeFirstColumn() {
        String[] first = { "Clermont", "200" };
        String[] second = { "Paris", "100" };

        assertTrue(multiColumnComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Compare second column when first is equal")
    void compareSecondColumnWhenFirstIsEqual() {
        String[] first = { "Paris", "100" };
        String[] second = { "Paris", "200" };

        assertTrue(multiColumnComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Compare greater value in second column")
    void compareGreaterValueInSecondColumn() {
        String[] first = { "Paris", "200" };
        String[] second = { "Paris", "100" };

        assertTrue(multiColumnComparator.compare(first, second) > 0);
    }

    @Test
    @DisplayName("Compare equal rows")
    void compareEqualRows() {
        String[] first = { "Paris", "100" };
        String[] second = { "Paris", "100" };

        assertEquals(0, multiColumnComparator.compare(first, second));
    }

    @Test
    @DisplayName("Continue when first column is empty")
    void continueWhenFirstColumnIsEmpty() {
        String[] first = { "", "100" };
        String[] second = { "", "200" };

        assertTrue(multiColumnComparator.compare(first, second) < 0);
    }

    // ----- Tests: Column Selection -----

    @Test
    @DisplayName("Respect configured column order")
    void respectConfiguredColumnOrder() {
        Comparateur reversedComparator = new Comparateur(new int[] { 1, 0 });

        String[] first = { "Paris", "100" };
        String[] second = { "Clermont", "200" };

        assertTrue(reversedComparator.compare(first, second) < 0);
    }

    @Test
    @DisplayName("Ignore unselected columns")
    void ignoreUnselectedColumns() {
        String[] first = { "Paris", "100" };
        String[] second = { "Paris", "200" };

        assertEquals(0, singleColumnComparator.compare(first, second));
    }
}
