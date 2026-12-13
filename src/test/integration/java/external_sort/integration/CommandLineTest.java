package external_sort.integration;

import app.App;
import external_sort.ExternalSortTestSupport;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Command Line Interface")
class CommandLineTest extends ExternalSortTestSupport {

    // ----- Tests: Argument Validation -----

    @Test
    @DisplayName("Handle missing arguments")
    void handleMissingArguments() {
        assertDoesNotThrow(() -> App.main(new String[] {}));
    }

    @Test
    @DisplayName("Handle missing column argument")
    void handleMissingColumnArgument() {
        assertDoesNotThrow(() -> App.main(new String[] { INPUT_FILE_NAME }));
    }

    @Test
    @DisplayName("Reject empty column argument")
    void rejectEmptyColumnArgument() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        assertThrows(IllegalArgumentException.class, () -> App.main(new String[] {
                file.toString(),
                " ; ; "
        }));
    }

    @Test
    @DisplayName("Reject comparison types as columns")
    void rejectComparisonTypesAsColumns() throws IOException {
        Path file = createCsv("Id;City\n1;Paris\n");

        assertThrows(IllegalArgumentException.class, () -> App.main(new String[] {
                file.toString(),
                "TXT;NUM;AUTO"
        }));
    }

    // ----- Tests: Input File Validation -----

    @Test
    @DisplayName("Reject missing input file from command line")
    void rejectMissingInputFileFromCommandLine() {
        Path file = tempDir.resolve(MISSING_FILE_NAME);

        assertThrows(FileNotFoundException.class, () -> App.main(new String[] {
                file.toString(),
                ID_COLUMN
        }));
    }

    @Test
    @DisplayName("Reject directory as input file")
    void rejectDirectoryAsInputFile() {
        assertThrows(FileNotFoundException.class, () -> App.main(new String[] {
                tempDir.toString(),
                ID_COLUMN
        }));
    }

    // ----- Tests: Sorting Execution -----

    @Test
    @DisplayName("Sort from command line with default mode")
    void sortFromCommandLineWithDefaultMode() throws IOException {
        Path file = createCsv(
                "Id\n" +
                        "10\n" +
                        "2\n");

        List<String> result = readOutputAfter(() -> assertDoesNotThrow(() -> App.main(new String[] {
                file.toString(),
                ID_COLUMN
        })));

        List<String> expected = List.of(
                "Id",
                "2",
                "10");

        assertEquals(expected, result);
    }

    @Test
    @DisplayName("Sort from command line with explicit modes")
    void sortFromCommandLineWithExplicitModes() throws IOException {
        Path file = createCsv(
                "City;Population\n" +
                        "Paris;200\n" +
                        "Lyon;300\n" +
                        "Paris;100\n");

        List<String> result = readOutputAfter(() -> assertDoesNotThrow(() -> App.main(new String[] {
                file.toString(),
                " ; City ; Population ; ",
                TEXT_NUMERIC_MODES
        })));

        List<String> expected = List.of(
                "City;Population",
                "Lyon;300",
                "Paris;100",
                "Paris;200");

        assertEquals(expected, result);
    }

    @Test
    @DisplayName("Respect explicit text mode from command line")
    void respectExplicitTextModeFromCommandLine()
            throws IOException {

        Path file = createCsv(
                "Id\n" +
                        "2\n" +
                        "10\n");

        List<String> result = readOutputAfter(() -> assertDoesNotThrow(() -> App.main(new String[] {
                file.toString(),
                ID_COLUMN,
                TEXT_MODE
        })));

        List<String> expected = List.of(
                "Id",
                "10",
                "2");

        assertEquals(expected, result);
    }
}
