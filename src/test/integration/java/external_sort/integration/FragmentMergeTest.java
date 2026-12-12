package external_sort.integration;

import external_sort.ExternalSort;
import external_sort.ExternalSortTestSupport;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FragmentMergeTest extends ExternalSortTestSupport {

    // ---------- Tests: Fragment Generation -----------

    @Test
    void sortFileSmallerThanCache() throws IOException {
        ExternalSort.M = 3;

        Path file = createCsv(
                "Id\n" +
                        "2\n" +
                        "1\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "2");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM"));
    }

    @Test
    void sortFileEqualToCacheSize() throws IOException {
        ExternalSort.M = 3;

        Path file = createCsv(
                "Id\n" +
                        "3\n" +
                        "2\n" +
                        "1\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "2",
                "3");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM"));
    }

    @Test
    void sortFileLargerThanCache() throws IOException {
        ExternalSort.M = 3;

        Path file = createCsv(
                "Id\n" +
                        "4\n" +
                        "3\n" +
                        "2\n" +
                        "1\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "2",
                "3",
                "4");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM"));
    }

    // ---------- Tests: Merge Behavior -----------

    @Test
    void mergeTwoFullFragments() throws IOException {
        ExternalSort.M = 3;

        Path file = createCsv(
                "Id\n" +
                        "6\n" +
                        "4\n" +
                        "2\n" +
                        "5\n" +
                        "3\n" +
                        "1\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "2",
                "3",
                "4",
                "5",
                "6");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM"));
    }

    @Test
    void mergeFragmentsAcrossMultiplePasses() throws IOException {
        ExternalSort.M = 3;

        Path file = createCsv(
                "Id\n" +
                        "7\n" +
                        "6\n" +
                        "5\n" +
                        "4\n" +
                        "3\n" +
                        "2\n" +
                        "1\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "2",
                "3",
                "4",
                "5",
                "6",
                "7");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM"));
    }

    @Test
    void preserveDuplicateValuesAcrossFragments() throws IOException {
        ExternalSort.M = 3;

        Path file = createCsv(
                "Id\n" +
                        "3\n" +
                        "1\n" +
                        "2\n" +
                        "3\n" +
                        "1\n" +
                        "2\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "1",
                "2",
                "2",
                "3",
                "3");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM"));
    }

    @Test
    void preserveRelativeOrderOfEqualKeysAcrossFragments()
            throws IOException {

        ExternalSort.M = 3;

        Path file = createCsv(
                "Id;City\n" +
                        "1;Paris\n" +
                        "2;Lyon\n" +
                        "3;Paris\n" +
                        "4;Paris\n" +
                        "5;Lyon\n" +
                        "6;Paris\n");

        List<String> expected = List.of(
                "Id;City",
                "2;Lyon",
                "5;Lyon",
                "1;Paris",
                "3;Paris",
                "4;Paris",
                "6;Paris");

        assertEquals(expected, sortCsv(
                file, new String[] { "City" }, "TXT"));
    }
}
