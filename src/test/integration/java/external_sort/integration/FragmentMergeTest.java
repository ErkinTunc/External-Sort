package external_sort.integration;

import external_sort.ExternalSort;
import external_sort.ExternalSortTestSupport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Fragment Merging")
class FragmentMergeTest extends ExternalSortTestSupport {

    // --------------- Constants ---------------

    private static final int SMALL_CACHE_CAPACITY = 3;
    private static final int CLEANUP_TEST_CACHE_CAPACITY = 4;

    private static final String EMPTY_CACHE_REPRESENTATION =
            "[null, null, null, null]";

    // --------------- Tests: Fragment Generation ---------------

    @Test
    @DisplayName("Sort file smaller than cache")
    void sortFileSmallerThanCache() throws IOException {
        Path file = createCsv(
                "Id\n" +
                        "2\n" +
                        "1\n");

        List<String> expected = List.of(
                "Id",
                "1",
                "2");

        assertEquals(expected, sortById(file));
    }

    @Test
    @DisplayName("Sort file equal to cache size")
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

        assertEquals(expected, sortById(file));
    }

    @Test
    @DisplayName("Sort file larger than cache")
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

        assertEquals(expected, sortById(file));
    }

    // --------------- Tests: Merge Behavior ---------------

    @Test
    @DisplayName("Merge two full fragments")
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

        assertEquals(expected, sortById(file));
    }

    @Test
    @DisplayName("Merge fragments across multiple passes")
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

        assertEquals(expected, sortById(file));
    }

    // --------------- Tests: Row Preservation ---------------

    @Test
    @DisplayName("Preserve duplicate values across fragments")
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

        assertEquals(expected, sortById(file));
    }

    @Test
    @DisplayName("Preserve relative order of equal keys across fragments")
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
                file,
                new String[] { CITY_COLUMN },
                TEXT_MODE,
                SMALL_CACHE_CAPACITY));
    }

    // --------------- Tests: Cache Cleanup ---------------

    @Test
    @DisplayName("Clear all cache slots after merging")
    void clearAllCacheSlotsAfterMerging() throws IOException {
        Path file = createCsv("Id\n5\n4\n3\n2\n1\n");

        ExternalSort sorter = new ExternalSort(
                file.toString(),
                new String[] { ID_COLUMN },
                NUMERIC_MODE,
                CLEANUP_TEST_CACHE_CAPACITY);

        readOutputAfter(sorter::sort);

        assertEquals(
                EMPTY_CACHE_REPRESENTATION,
                sorter.toString());
    }

    // --------------- Helpers ---------------

    private List<String> sortById(Path file) throws IOException {
        return sortCsv(
                file,
                new String[] { ID_COLUMN },
                NUMERIC_MODE,
                SMALL_CACHE_CAPACITY);
    }
}