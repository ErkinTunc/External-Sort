package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Column Priority")
class ComparatorColumnPriorityTest {

    // --------------- Constants ---------------

    private static final int FIRST_COLUMN_INDEX = 0;
    private static final int SECOND_COLUMN_INDEX = 1;

    // --------------- Fields ---------------

    private Comparateur singleColumnComparator;
    private Comparateur multiColumnComparator;

    // --------------- Setup ---------------

    @BeforeEach
    void setUp() {
        singleColumnComparator = new Comparateur(
                new int[] { FIRST_COLUMN_INDEX });

        multiColumnComparator = new Comparateur(
                new int[] {
                        FIRST_COLUMN_INDEX,
                        SECOND_COLUMN_INDEX
                });
    }

    // --------------- Tests: Column Priority ---------------

    @Test
    @DisplayName("Prioritize first column")
    void prioritizeFirstColumn() {
        String[] firstTuple = { "Clermont", "200" };
        String[] secondTuple = { "Paris", "100" };

        assertTrue(multiColumnComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Compare second column when first is equal")
    void compareSecondColumnWhenFirstIsEqual() {
        String[] firstTuple = { "Paris", "100" };
        String[] secondTuple = { "Paris", "200" };

        assertTrue(multiColumnComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Compare greater value in second column")
    void compareGreaterValueInSecondColumn() {
        String[] firstTuple = { "Paris", "200" };
        String[] secondTuple = { "Paris", "100" };

        assertTrue(multiColumnComparator.compare(firstTuple, secondTuple) > 0);
    }

    @Test
    @DisplayName("Compare equal rows")
    void compareEqualRows() {
        String[] firstTuple = { "Paris", "100" };
        String[] secondTuple = { "Paris", "100" };

        assertEquals(0, multiColumnComparator.compare(firstTuple, secondTuple));
    }

    @Test
    @DisplayName("Continue when first column is empty")
    void continueWhenFirstColumnIsEmpty() {
        String[] firstTuple = { "", "100" };
        String[] secondTuple = { "", "200" };

        assertTrue(multiColumnComparator.compare(firstTuple, secondTuple) < 0);
    }

    // --------------- Tests: Column Selection ---------------

    @Test
    @DisplayName("Respect configured column order")
    void respectConfiguredColumnOrder() {
        Comparateur reversedComparator = new Comparateur(
                new int[] {
                        SECOND_COLUMN_INDEX,
                        FIRST_COLUMN_INDEX
                });

        String[] firstTuple = { "Paris", "100" };
        String[] secondTuple = { "Clermont", "200" };

        assertTrue(reversedComparator.compare(firstTuple, secondTuple) < 0);
    }

    @Test
    @DisplayName("Ignore unselected columns")
    void ignoreUnselectedColumns() {
        String[] firstTuple = { "Paris", "100" };
        String[] secondTuple = { "Paris", "200" };

        assertEquals(0, singleColumnComparator.compare(firstTuple, secondTuple));
    }
}