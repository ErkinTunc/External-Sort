package external_sort;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ComparateurTest {

    private Comparateur comparateur;

    // ---------- Setup -----------

    @BeforeEach
    void setUp() {
        comparateur = new Comparateur(new int[]{0});
    }

    // ---------- Tests: Ordering Behavior -----------

    @Test
    void compareSmallerNumericValue() {
        String[] first = {"2"};
        String[] second = {"10"};

        assertTrue(comparateur.compare(first, second) < 0);
    }

    @Test
    void compareGreaterNumericValue() {
        String[] first = {"10"};
        String[] second = {"2"};

        assertTrue(comparateur.compare(first, second) > 0);
    }

    @Test
    void compareEqualNumericValues() {
        String[] first = {"10"};
        String[] second = {"10"};

        assertEquals(0, comparateur.compare(first, second));
    }

    @Test
    void compareTextValues() {
        String[] first = {"Clermont"};
        String[] second = {"Paris"};

        assertTrue(comparateur.compare(first, second) < 0);
    }

    // ---------- Tests: Comparison Modes -----------

    @Test
    void compareNumericStringsAsText() {
        Comparateur textComparateur = new Comparateur(
                new int[]{0},
                new Comparateur.Type[]{Comparateur.Type.TXT}
        );

        String[] first = {"10"};
        String[] second = {"2"};

        assertTrue(textComparateur.compare(first, second) < 0);
    }

    // ---------- Tests: Boundary Cases -----------

    @Test
    void compareLongNumericValues() {
        String[] first = {"3000000000"};
        String[] second = {"4000000000"};

        assertTrue(comparateur.compare(first, second) < 0);
    }
}