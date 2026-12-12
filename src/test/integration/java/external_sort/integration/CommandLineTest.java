package external_sort.integration;

import external_sort.TriExterne;
import external_sort.TriExterneTestSupport;

import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandLineTest extends TriExterneTestSupport {

    // ---------- Tests: Command Line Arguments -----------

    @Test
    void handleMissingArguments() {
        assertDoesNotThrow(() -> TriExterne.main(new String[] {}));
    }

    @Test
    void handleMissingColumnArgument() {
        assertDoesNotThrow(() -> TriExterne.main(new String[] { "input.csv" }));
    }

    @Test
    void rejectMissingInputFileFromCommandLine() {
        Path file = tempDir.resolve("missing.csv");

        assertThrows(FileNotFoundException.class, () -> TriExterne.main(new String[] {
                file.toString(),
                "Id"
        }));
    }

    @Test
    void rejectDirectoryAsInputFile() {
        assertThrows(FileNotFoundException.class, () -> TriExterne.main(new String[] {
                tempDir.toString(),
                "Id"
        }));
    }

    @Test
    void rejectEmptyColumnArgument() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        assertThrows(IllegalArgumentException.class, () -> TriExterne.main(new String[] {
                file.toString(),
                " ; ; "
        }));
    }

    @Test
    void rejectComparisonTypesAsColumns() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        assertThrows(IllegalArgumentException.class, () -> TriExterne.main(new String[] {
                file.toString(),
                "TXT;NUM;AUTO"
        }));
    }

    @Test
    void sortFromCommandLineWithDefaultMode() throws IOException {
        Path file = createCsv(
                "Id\n" +
                        "10\n" +
                        "2\n");

        List<String> result = readOutputAfter(() -> assertDoesNotThrow(() -> TriExterne.main(new String[] {
                file.toString(),
                "Id"
        })));

        List<String> expected = List.of(
                "Id",
                "2",
                "10");

        assertEquals(expected, result);
    }

    @Test
    void sortFromCommandLineWithExplicitModes() throws IOException {
        Path file = createCsv(
                "City;Population\n" +
                        "Paris;200\n" +
                        "Lyon;300\n" +
                        "Paris;100\n");

        List<String> result = readOutputAfter(() -> assertDoesNotThrow(() -> TriExterne.main(new String[] {
                file.toString(),
                " ; City ; Population ; ",
                "TXT;NUM"
        })));

        List<String> expected = List.of(
                "City;Population",
                "Lyon;300",
                "Paris;100",
                "Paris;200");

        assertEquals(expected, result);
    }

    @Test
    void respectExplicitTextModeFromCommandLine()
            throws IOException {

        Path file = createCsv(
                "Id\n" +
                        "2\n" +
                        "10\n");

        List<String> result = readOutputAfter(() -> assertDoesNotThrow(() -> TriExterne.main(new String[] {
                file.toString(),
                "Id",
                "TXT"
        })));

        List<String> expected = List.of(
                "Id",
                "10",
                "2");

        assertEquals(expected, result);
    }
}
