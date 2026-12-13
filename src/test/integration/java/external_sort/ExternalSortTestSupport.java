package external_sort;

import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public abstract class ExternalSortTestSupport {

    // --------------- Constants ---------------

    protected static final int DEFAULT_TEST_CACHE_CAPACITY = 10;

    protected static final String NUMERIC_MODE = "NUM";
    protected static final String TEXT_MODE = "TXT";
    protected static final String AUTO_MODE = "AUTO";
    protected static final String TEXT_NUMERIC_MODES = "TXT;NUM";

    protected static final String ID_COLUMN = "Id";
    protected static final String CITY_COLUMN = "City";
    protected static final String POPULATION_COLUMN = "Population";

    protected static final String INPUT_FILE_NAME = "input.csv";
    protected static final String MISSING_FILE_NAME = "missing.csv";

    protected static final Path OUTPUT_FILE = Path.of("output", "sorted.csv");

    private static final String BACKUP_FILE_NAME = "backup.csv";

    // --------------- Setup ---------------

    @TempDir
    protected Path tempDir;

    // --------------- CSV Helpers ---------------

    protected Path createCsv(String content) throws IOException {
        Path file = tempDir.resolve(INPUT_FILE_NAME);
        return Files.writeString(file, content);
    }

    // --------------- Sorting Helpers ---------------

    protected List<String> sortCsv(
            Path file, String[] columns, String types)
            throws IOException {

        return sortCsv(
                file,
                columns,
                types,
                DEFAULT_TEST_CACHE_CAPACITY);
    }

    /**
     * Sorts a CSV file using the specified columns, comparison modes
     * and cache capacity without overwriting an existing output file
     * permanently.
     *
     * @param file          input CSV file
     * @param columns       sorting columns in priority order
     * @param types         comparison modes
     * @param cacheCapacity maximum number of rows in the cache
     * @return sorted CSV lines, or null if no output is produced
     * @throws IOException if sorting or file handling fails
     */
    protected List<String> sortCsv(
            Path file, String[] columns, String types,
            int cacheCapacity) throws IOException {

        return readOutputAfter(() -> {
            ExternalSort sorter = new ExternalSort(
                    file.toString(),
                    columns,
                    types,
                    cacheCapacity);

            sorter.sort();
        });
    }

    // --------------- Output Management ---------------

    /**
     * Executes a sorting action and reads its generated output.
     * Temporarily backs up any existing output file and restores it
     * after execution. If no previous output existed, removes the
     * generated file instead.
     *
     * Cleanup is attempted even when the sorting action fails.
     * This method is not intended for concurrent execution.
     *
     * @param action sorting operation to execute
     * @return generated CSV lines, or null if no output is produced
     * @throws IOException if the action or file handling fails
     */
    protected List<String> readOutputAfter(SortAction action)
            throws IOException {

        Path backup = tempDir.resolve(BACKUP_FILE_NAME);

        boolean existingOutput = Files.exists(OUTPUT_FILE);

        if (existingOutput) {
            Files.move(OUTPUT_FILE, backup);
        }

        try {
            action.run();

            if (!Files.exists(OUTPUT_FILE)) {
                return null;
            }

            return Files.readAllLines(OUTPUT_FILE);

        } finally {
            if (existingOutput) {
                Files.move(
                        backup,
                        OUTPUT_FILE,
                        StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.deleteIfExists(OUTPUT_FILE);
            }
        }
    }

    // --------------- Functional Interfaces ---------------

    @FunctionalInterface
    protected interface SortAction {
        void run() throws IOException;
    }
}