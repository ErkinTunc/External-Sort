package app;

import console.Terminal;
import external_sort.ExternalSort;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Arrays;

/**
 * Provides the command-line interface for the external sorting engine.
 * Validates input arguments, configures the sorter and reports execution time.
 */
public class App {

    // --------------- Constants ---------------

    private static final int MIN_ARGUMENT_COUNT = 2;

    private static final int INPUT_PATH_INDEX = 0;
    private static final int COLUMNS_INDEX = 1;
    private static final int TYPES_INDEX = 2;

    private static final String ARGUMENT_SEPARATOR = ";";

    // --------------- Entry Point ---------------

    /**
     * Executes external sorting using the supplied command-line arguments.
     * Displays usage instructions when required arguments are missing.
     * Defaults to AUTO comparison mode when no types are provided.
     *
     * @param args CSV file path, sorting columns and optional comparison types
     * @throws Exception if input validation or sorting fails
     */
    public static void main(String[] args) throws Exception {
        if (args.length < MIN_ARGUMENT_COUNT) {
            printUsage();
            return;
        }

        long startTime = System.currentTimeMillis();

        String inputPath = validateInputFile(args[INPUT_PATH_INDEX]);
        String[] columns = parseColumns(args[COLUMNS_INDEX]);
        String typesCsv = args.length > TYPES_INDEX ? args[TYPES_INDEX] : null;

        ExternalSort sorter = new ExternalSort(inputPath, columns, typesCsv);
        Terminal.info("========================================");
        Terminal.info("          EXTERNAL SORT ENGINE");
        Terminal.info("========================================");
        System.out.println("Input file       : " + inputPath);
        System.out.println("Sort columns     : " + String.join(", ", columns));
        System.out.println("Comparison modes : " + (typesCsv == null || typesCsv.trim().isEmpty() ? "AUTO" : typesCsv));
        System.out.println();

        sorter.sort();

        printExecutionTime(startTime);
    }

    // ------- Helper Methods -------

    private static void printUsage() {
        Terminal.info("Usage: <csv-file> <columns> [comparison-modes]");
        System.out.println("Example: data/communes.csv REG;COM TXT;TXT");
        System.out.println("Comparison modes: NUM, TXT, AUTO (default)");
        System.out.println("Separate columns and modes with semicolons.");
        System.out.println("PowerShell: quote arguments containing semicolons.");
    }

    /**
     * Validates that the supplied path refers to an existing regular file
     * rather than a missing file or directory.
     *
     * @param inputPath path supplied through the command line
     * @return the original validated input path
     * @throws FileNotFoundException if the path does not refer to an existing file
     */
    private static String validateInputFile(String inputPath)
            throws FileNotFoundException {

        File inputFile = new File(inputPath);

        if (!inputFile.exists() || !inputFile.isFile()) {
            throw new FileNotFoundException(
                    "Input file not found: " + inputFile.getPath());
        }

        return inputPath;
    }

    /**
     * Parses semicolon-separated column names while preserving their priority
     * order.
     * Removes surrounding whitespace and ignores empty entries.
     * Rejects arguments containing only comparison mode names to prevent
     * confusion between column and type arguments.
     *
     * @param columnArgument raw column argument
     * @return non-empty column names in the requested order
     * @throws IllegalArgumentException if no valid columns are provided
     *                                  or all entries are comparison mode names
     */
    private static String[] parseColumns(String columnArgument) {
        String[] columns = Arrays.stream(columnArgument.split(ARGUMENT_SEPARATOR))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toArray(String[]::new);

        if (columns.length == 0) {
            throw new IllegalArgumentException(
                    "No valid columns provided. Example: \"REG;COM\"");
        }

        // Guard against accidentally passing comparison modes as the column argument.
        boolean looksLikeTypesOnly = Arrays.stream(columns)
                .allMatch(value -> value.equalsIgnoreCase("TXT")
                        || value.equalsIgnoreCase("NUM")
                        || value.equalsIgnoreCase("AUTO"));

        if (looksLikeTypesOnly) {
            throw new IllegalArgumentException(
                    "The second argument must contain column names, not comparison modes.\n"
                            + "Example: data.csv \"REG;COM\" \"TXT;TXT\"");
        }

        return columns;
    }

    private static void printExecutionTime(long startTime) {
        System.out.println("Execution time   : " + (System.currentTimeMillis() - startTime) + " ms");
    }
}
