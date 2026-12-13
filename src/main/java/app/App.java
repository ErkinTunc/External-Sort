package app;

import external_sort.ExternalSort;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Arrays;

public class App {

    // ----- Entry Point -----

    /**
     * Runs the external sort from command-line arguments.
     * Uses automatic comparison modes when no types are provided.
     *
     * @param args CSV file path, sorting columns and optional comparison types
     * @throws Exception if validation or sorting fails
     */
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            printUsage();
            return;
        }

        long startTime = System.currentTimeMillis();

        String inputPath = validateInputFile(args[0]);
        String[] columns = parseColumns(args[1]);
        String typesCsv = args.length >= 3 ? args[2] : null;

        ExternalSort sorter = new ExternalSort(inputPath, columns, typesCsv);
        sorter.sort();

        printExecutionTime(startTime);
    }

    // --- Helper Methods ---

    private static void printUsage() {
        System.out.println("Le premier argument est un fichier CSV");
        System.out.println("Le deuxième argument est les colonnes pour le tri");
        System.out.println(
                "Le troisième argument (optionnel) est les types (NUM;TXT;...) par colonne Sinon automatique");
        System.out.println("PowerShell: utilisez des guillemets pour ';' : \"COL1;COL2\"");
    }

    private static String validateInputFile(String inputPath)
            throws FileNotFoundException {

        File inputFile = new File(inputPath);

        if (!inputFile.exists() || !inputFile.isFile()) {
            throw new FileNotFoundException(
                    "Fichier introuvable: " + inputFile.getPath());
        }

        return inputPath;
    }

    /**
     * Parses semicolon-separated column names, ignoring empty entries
     * and surrounding whitespace.
     *
     * @param columnArgument raw column argument
     * @return column names in the requested order
     * @throws IllegalArgumentException if no valid columns are provided
     *         or the argument contains only comparison mode names
     */
    private static String[] parseColumns(String columnArgument) {
        String[] columns = Arrays.stream(columnArgument.split(";"))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toArray(String[]::new);

        if (columns.length == 0) {
            throw new IllegalArgumentException(
                    "Aucune colonne valide fournie. Exemple: \"REG;COM\"");
        }

        // Detect when comparison modes are passed instead of column names.
        boolean looksLikeTypesOnly = Arrays.stream(columns)
                .allMatch(value -> value.equalsIgnoreCase("TXT")
                        || value.equalsIgnoreCase("NUM")
                        || value.equalsIgnoreCase("AUTO"));

        if (looksLikeTypesOnly) {
            throw new IllegalArgumentException(
                    "2e argument doit être la liste des colonnes, pas les types.\n"
                            + "Ex: java ... data.csv \"REG;COM\" \"TXT;TXT\"");
        }

        return columns;
    }

    private static void printExecutionTime(long startTime) {
        System.out.println(
                "Temps d'éxécution : "
                        + (System.currentTimeMillis() - startTime) + "ms");
    }
}