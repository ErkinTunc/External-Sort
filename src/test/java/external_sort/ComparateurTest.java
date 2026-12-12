package external_sort;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ComparateurTest {

    @Test
    void compareNumericValues() {
        Comparateur comparateur = new Comparateur(new int[]{0});

        String[] first = {"2"};
        String[] second = {"10"};

        assertTrue(comparateur.compare(first, second) < 0);
    }
}