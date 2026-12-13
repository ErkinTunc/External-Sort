package external_sort;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Configuration")
class ComparatorConfigurationTest {

    // --------------- Constants ---------------

    private static final int FIRST_COLUMN_INDEX = 0;
    private static final int SECOND_COLUMN_INDEX = 1;

    // --------------- Tests: Constructor Validation ---------------

    @Test
    @DisplayName("Reject null column indices")
    void rejectNullIndices() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparateur(
                        null,
                        new Comparateur.Type[] {
                                Comparateur.Type.AUTO
                        }));
    }

    @Test
    @DisplayName("Reject null comparison types")
    void rejectNullTypes() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparateur(
                        new int[] { FIRST_COLUMN_INDEX },
                        null));
    }

    @Test
    @DisplayName("Reject fewer types than column indices")
    void rejectFewerTypesThanIndices() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparateur(
                        new int[] {
                                FIRST_COLUMN_INDEX,
                                SECOND_COLUMN_INDEX
                        },
                        new Comparateur.Type[] {
                                Comparateur.Type.AUTO
                        }));
    }

    @Test
    @DisplayName("Reject more types than column indices")
    void rejectMoreTypesThanIndices() {
        assertThrows(IllegalArgumentException.class,
                () -> new Comparateur(
                        new int[] { FIRST_COLUMN_INDEX },
                        new Comparateur.Type[] {
                                Comparateur.Type.AUTO,
                                Comparateur.Type.TXT
                        }));
    }

    // --------------- Tests: Valid Configuration ---------------

    @Test
    @DisplayName("Accept matching column indices and comparison types")
    void acceptMatchingIndicesAndTypes() {
        assertDoesNotThrow(() -> new Comparateur(
                new int[] { FIRST_COLUMN_INDEX },
                new Comparateur.Type[] {
                        Comparateur.Type.AUTO
                }));
    }

    @Test
    @DisplayName("Accept empty configuration")
    void acceptEmptyConfiguration() {
        assertDoesNotThrow(() -> new Comparateur(
                new int[] {},
                new Comparateur.Type[] {}));
    }

    // --------------- Tests: Encapsulation ---------------

    @Test
    @DisplayName("Protect configuration from input array changes")
    void protectConfigurationFromInputArrayChanges() {
        int[] columnIndices = { FIRST_COLUMN_INDEX };

        Comparateur.Type[] comparisonTypes = {
                Comparateur.Type.NUM
        };

        Comparateur comparator = new Comparateur(
                columnIndices,
                comparisonTypes);

        columnIndices[0] = SECOND_COLUMN_INDEX;
        comparisonTypes[0] = Comparateur.Type.TXT;

        assertConfigurationUnchanged(comparator);
    }

    @Test
    @DisplayName("Protect configuration from returned array changes")
    void protectConfigurationFromReturnedArrayChanges() {
        Comparateur comparator = new Comparateur(
                new int[] { FIRST_COLUMN_INDEX },
                new Comparateur.Type[] {
                        Comparateur.Type.NUM
                });

        comparator.getColumnIndices()[0] = SECOND_COLUMN_INDEX;
        comparator.getComparisonTypes()[0] = Comparateur.Type.TXT;

        assertConfigurationUnchanged(comparator);
    }

    // --------------- Helpers ---------------

    /**
     * Verifies that the original single-column numeric configuration
     * remains unchanged after external array modifications.
     *
     * @param comparator comparator whose configuration is inspected
     */
    private void assertConfigurationUnchanged(Comparateur comparator) {
        assertArrayEquals(
                new int[] { FIRST_COLUMN_INDEX },
                comparator.getColumnIndices());

        assertArrayEquals(
                new Comparateur.Type[] { Comparateur.Type.NUM },
                comparator.getComparisonTypes());
    }
}