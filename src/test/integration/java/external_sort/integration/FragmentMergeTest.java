package external_sort.integration;

import external_sort.ExternalSort;
import external_sort.ExternalSortTestSupport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FragmentMergeTest extends ExternalSortTestSupport {

    // ---------- Tests: Fragment Generation -----------

    @Test
    void sortFileSmallerThanCache() throws IOException {
        Path file = createCsv(
                "Id\n" +
                        "2\n" +
                        "1\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "2");

        assertEquals(expected, sortCsv(
                file, new String[] { "Id" }, "NUM", 3));
    }

    @Test
    void sortFileEqualToCacheSize() throws IOException {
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
                file, new String[] { "Id" }, "NUM", 3));
    }

    @Test
    void sortFileLargerThanCache() throws IOException {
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
                file, new String[] { "Id" }, "NUM", 3));
    }

    // ---------- Tests: Merge Behavior -----------

    @Test
    void mergeTwoFullFragments() throws IOException {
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
                file, new String[] { "Id" }, "NUM", 3));
    }

    @Test
    void mergeFragmentsAcrossMultiplePasses() throws IOException {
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
                file, new String[] { "Id" }, "NUM", 3));
    }

    @Test
    void preserveDuplicateValuesAcrossFragments() throws IOException {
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
                file, new String[] { "Id" }, "NUM", 3));
    }

    @Test
    void preserveRelativeOrderOfEqualKeysAcrossFragments()
            throws IOException {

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
                file, new String[] { "City" }, "TXT", 3));
    }

    // ----- Tests: Cache Cleanup -----

    @Test
    @DisplayName("Clear all cache slots after merging")
    void clearAllCacheSlotsAfterMerging() throws IOException {
        Path file = createCsv("Id\n5\n4\n3\n2\n1\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { "Id" },
                "NUM",
                4);

        readOutputAfter(sorter::sort);

        assertEquals(
                "[null, null, null, null]",
                sorter.toString());
    }
}