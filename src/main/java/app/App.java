package app;

import external_sort.ExternalSort;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Arrays;

public class App {

    // ----- Entry Point -----

    public static void main(String[] args) throws Exception {

        // === test du comparateur ===
        // ExternalSort.testComparator();

        // exécution du tri externe
        if (args.length < 2) {
            System.out.println("Le premier argument est un fichier CSV");
            System.out.println("Le deuxième argument est les colonnes pour le tri");
            System.out.println(
                    "Le troisième argument (optionnel) est les types (NUM;TXT;...) par colonne Sinon automatique");
            System.out.println("PowerShell: utilisez des guillemets pour ';' : \"COL1;COL2\"");
            return;
        }

        // mesurer le temps d'exécution
        long startTime = System.currentTimeMillis();

        // lancer le tri externe
        String inputPath = args[0];
        File inputFile = new File(inputPath);

        if (!inputFile.exists() || !inputFile.isFile()) {
            throw new FileNotFoundException("Fichier introuvable: " + inputFile.getPath());
        }

        String[] columns = Arrays.stream(args[1].split(";"))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toArray(String[]::new);

        if (columns.length == 0) {
            throw new IllegalArgumentException("Aucune colonne valide fournie. Exemple: \"REG;COM\"");
        }

        // Heuristic: if user forgot columns and passed types as 2nd arg (e.g.
        // "TXT;NUM")
        boolean looksLikeTypesOnly = Arrays.stream(columns)
                .allMatch(value -> value.equalsIgnoreCase("TXT") || value.equalsIgnoreCase("NUM")
                        || value.equalsIgnoreCase("AUTO"));

        if (looksLikeTypesOnly) {
            throw new IllegalArgumentException(
                    "2e argument doit être la liste des colonnes, pas les types.\n" +
                            "Ex: java ... data.csv \"REG;COM\" \"TXT;TXT\"");
        }

        String typesCsv = (args.length >= 3) ? args[2] : null; // null => AUTO

        ExternalSort sorter = new ExternalSort(inputPath, columns, typesCsv);

        sorter.sort();

        System.out.println("Temps d'éxécution : " + (System.currentTimeMillis() - startTime) + "ms");
    }
}