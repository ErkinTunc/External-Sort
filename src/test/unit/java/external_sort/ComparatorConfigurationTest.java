package external_sort;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Comparator Configuration")
class ComparatorConfigurationTest {

    // ----- Tests: Constructor Validation -----

    @Test
    @DisplayName("Reject null column indices")
    void rejectNullIndices() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(
                null,
                new Comparateur.Type[] { Comparateur.Type.AUTO }));
    }

    @Test
    @DisplayName("Reject null comparison types")
    void rejectNullTypes() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(new int[] { 0 }, null));
    }

    @Test
    @DisplayName("Reject fewer types than column indices")
    void rejectFewerTypesThanIndices() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(
                new int[] { 0, 1 },
                new Comparateur.Type[] { Comparateur.Type.AUTO }));
    }

    @Test
    @DisplayName("Reject more types than column indices")
    void rejectMoreTypesThanIndices() {
        assertThrows(IllegalArgumentException.class, () -> new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] {
                        Comparateur.Type.AUTO,
                        Comparateur.Type.TXT
                }));
    }

    @Test
    @DisplayName("Accept matching column indices and comparison types")
    void acceptMatchingIndicesAndTypes() {
        assertDoesNotThrow(() -> new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.AUTO }));
    }

    @Test
    @DisplayName("Accept empty configuration")
    void acceptEmptyConfiguration() {
        assertDoesNotThrow(() -> new Comparateur(
                new int[] {},
                new Comparateur.Type[] {}));
    }

    // ----- Tests: Encapsulation -----

    @Test
    @DisplayName("Protect configuration from input array changes")
    void protectConfigurationFromInputArrayChanges() {
        int[] indices = { 0 };
        Comparateur.Type[] types = { Comparateur.Type.NUM };

        Comparateur comparator = new Comparateur(indices, types);

        indices[0] = 1;
        types[0] = Comparateur.Type.TXT;

        assertArrayEquals(
                new int[] { 0 },
                comparator.getColumnIndices());

        assertArrayEquals(
                new Comparateur.Type[] { Comparateur.Type.NUM },
                comparator.getComparisonTypes());
    }

    @Test
    @DisplayName("Protect configuration from returned array changes")
    void protectConfigurationFromReturnedArrayChanges() {
        Comparateur comparator = new Comparateur(
                new int[] { 0 },
                new Comparateur.Type[] { Comparateur.Type.NUM });

        comparator.getColumnIndices()[0] = 1;
        comparator.getComparisonTypes()[0] = Comparateur.Type.TXT;

        assertArrayEquals(
                new int[] { 0 },
                comparator.getColumnIndices());

        assertArrayEquals(
                new Comparateur.Type[] { Comparateur.Type.NUM },
                comparator.getComparisonTypes());
    }
}
