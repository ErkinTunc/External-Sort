package external_sort;

import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public abstract class ExternalSortTestSupport {

    // ----- Constants -----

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

    // ----- Setup -----

    @TempDir
    protected Path tempDir;

    // ----- Helpers -----

    protected Path createCsv(String content) throws IOException {
        Path file = tempDir.resolve(INPUT_FILE_NAME);
        return Files.writeString(file, content);
    }

    protected List<String> sortCsv(
            Path file, String[] columns, String types)
            throws IOException {

        return sortCsv(file, columns, types, DEFAULT_TEST_CACHE_CAPACITY);
    }

    protected List<String> sortCsv(
            Path file, String[] columns, String types,
            int cacheCapacity) throws IOException {

        return readOutputAfter(() -> {
            ExternalSort sorter = new ExternalSort(
                    file.toString(), columns, types, cacheCapacity);

            sorter.sort();
        });
    }

    protected List<String> readOutputAfter(SortAction action)
            throws IOException {

        Path output = OUTPUT_FILE;
        Path backup = tempDir.resolve(BACKUP_FILE_NAME);

        boolean existingOutput = Files.exists(output);

        if (existingOutput) {
            Files.move(output, backup);
        }

        try {
            action.run();

            if (!Files.exists(output)) {
                return null;
            }

            return Files.readAllLines(output);

        } finally {
            if (existingOutput) {
                Files.move(
                        backup,
                        output,
                        StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.deleteIfExists(output);
            }
        }
    }

    @FunctionalInterface
    protected interface SortAction {
        void run() throws IOException;
    }
}
