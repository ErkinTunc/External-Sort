package external_sort;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

public abstract class ExternalSortTestSupport {

    // ---------- Setup -----------

    @TempDir
    protected Path tempDir;

    private int originalMemorySize;

    @BeforeEach
    void setUp() {
        originalMemorySize = ExternalSort.M;
        ExternalSort.M = 10;
    }

    @AfterEach
    void tearDown() {
        ExternalSort.M = originalMemorySize;
    }

    // ---------- Helpers -----------

    protected Path createCsv(String content) throws IOException {
        Path file = tempDir.resolve("input.csv");
        return Files.writeString(file, content);
    }

    protected List<String> sortCsv(
            Path file, String[] columns, String types)
            throws IOException {

        return readOutputAfter(() -> {
            ExternalSort sorter = new ExternalSort(
                    file.toString(), columns, types);

            sorter.sort();
        });
    }

    protected List<String> readOutputAfter(SortAction action)
            throws IOException {

        Path output = Path.of("output", "sorted.csv");
        Path backup = tempDir.resolve("backup.csv");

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