package external_sort;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComparatorConfigurationTest {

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
}
