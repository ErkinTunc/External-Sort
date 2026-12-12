
/**
 * TriExterne.java : implémente un tri externe sur un fichier CSV.
 * 
 * Fonctionnalités :
 * - Lit un fichier CSV avec une entête (noms de colonnes).
 * - Trie les lignes selon une ou plusieurs colonnes (comme ORDER BY en SQL).
 * - Utilise un tri externe avec un cache de taille M (nombre de lignes).
 * - Génère des fragments triés, puis les fusionne par groupes de (M-1).
 * - Produit un fichier trié final.
 * - Nettoie les fragments temporaires après usage.
 * - Permet de gérer des fichiers plus grands que la mémoire disponible.
 * 
 * Usage: java TriExterne <fichier.csv> <colonne1;colonne2;...> [<type1;type2;...>(optionnel)]
 * Exemple: java TriExterne data.csv "Nom;Age"
 *          java TriExterne data.csv "Nom;Age" "TXT;NUM"
 * 
 * Limite: M doit être au moins 3 pour permettre la fusion.
 * 
 * @author Erkin Tunc BOYA
 * @version 1.15
 * @since   2025-10-01
 * 
 * @see     Comparateur
 * @throws  RuntimeException si une colonne demandée n’existe pas dans l’entête
 */

/**
 * Q1: BufferedReader fichierInit : permet de lire le fichier CSV initial de façon efficace.
 *     C’est efficace car il lit les données avec un buffer(un block), donc on n’a pas besoin de charger
 *     tout le fichier en mémoire et on évite de faire une lecture pour chaque caractère.
 *
 * Q2: int[] indices : ce tableau contient, pour chaque colonne demandée pour le tri,
 *     sa position (indice) dans l'entête du fichier CSV.
 *     Exemple: si on trie par ["Nom","Age"] et que dans le CSV l'entête est
 *     ["Id","Nom","Ville","Age"], alors indices = [1,3].
 *     Cela permet au comparateur de savoir sur quelles colonnes et dans quel ordre
 *     comparer les lignes.               
 * 
 * Q5: Quand on compare les n-uplets (9) et (10) sur la colonne COM,
 *     on obtient "Andert-et-Condon" < "Anglefort".
 *     La raison: String.compareTo fait une comparaison lexicographique
 *     caractère par caractère. Ici, "Andert..." vient avant "Anglefort"
 *     dans l’ordre alphabétique.
 * 
 *     Si on compare avec deux colonnes (REG, COM),
 *     les deux REG sont identiques ("Auvergne-Rhône-Alpes"),
 *     donc la comparaison continue sur COM et donne le même résultat.
 *
 * Q12: Trop de fragments pour Q12 (3499 > 9). Il faut avoir au plus M-1 fragments
 *      pour pouvoir les fusionner en une seule passe.
 *      Avec M=10, on peut fusionner au plus 9 fragments à la fois.
 * 
 **/

package external_sort;

import java.io.*;
import java.util.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import java.nio.charset.StandardCharsets;

public class TriExterne {
    // size of the cache in number of n-uplet
    // M >= 3
    public static int M = 10;
    public final String[][] cache; // cache en mémoire pour stocker temporairement les lignes
    public final String path; // chemin du fichier CSV à trier
    public final String[] header; // liste des noms de colonnes du fichier CSV
    public final Comparateur comparator; // comparateur pour trier les lignes selon les colonnes demandées

    private final Path runDir; // tmp/fragments/run_YYYYMMDD_HHMMSS
    private final Path outputDir; // output/

    /**
     * Constructeur rétro-compatible : types AUTO (déduction à la volée).
     */
    public TriExterne(String path, String[] columns) throws IOException {
        this(path, columns, null);// null => AUTO
    }

    /**
     * Constructeur de TriExterne : ouvre le fichier CSV et prépare le tri.
     * - Lit l'entête du fichier pour récupérer les noms de colonnes.
     * - Vérifie que les colonnes demandées pour le tri existent.
     * - Crée un comparateur basé sur ces colonnes.
     * - Initialise un cache en mémoire pour stocker temporairement les lignes.
     *
     * <p>
     * Constructeur typé : force NUM/TXT par colonne (même longueur que colonnes).
     * </p>
     * 
     * @param path     le chemin du fichier CSV à trier
     * @param columns le nom des colonnes d'une table (comme dans une clause ORDER
     *                 BY en SQL)
     * @throws FileNotFoundException si le fichier n'existe pas
     * @throws IOException           si le fichier n'existe pas ou si une erreur de
     *                               lecture
     */
    public TriExterne(String path, String[] columns, String typesCsv) throws IOException {
        this.path = path;

        try (BufferedReader headerReader = new BufferedReader(
                new InputStreamReader(new FileInputStream(path), StandardCharsets.UTF_8))) {
            String headerLine = headerReader.readLine();
            if (headerLine == null) {
                throw new IOException("Fichier CSV vide: " + path);
            }
            this.header = headerLine.split(";", -1);
        }

        this.runDir = createRunDir();
        this.outputDir = Paths.get("output");

        // Résoudre indices
        int[] columnIndices = new int[columns.length];
        for (int i = 0; i < columns.length; i++) {
            columnIndices[i] = -1;
            for (int j = 0; j < header.length; j++) {
                if (header[j].equals(columns[i])) {
                    columnIndices[i] = j;
                    break;
                }
            }
            if (columnIndices[i] == -1)
                throw new RuntimeException("Colonne inconnue dans l'entête: " + columns[i]);
        }

        // Types: si null/vides => AUTO, sinon parse "NUM;TXT;..."
        Comparateur.Type[] comparisonTypes;
        if (typesCsv == null || typesCsv.trim().isEmpty()) {
            comparisonTypes = new Comparateur.Type[columns.length];
            Arrays.fill(comparisonTypes, Comparateur.Type.AUTO);
        } else {
            String[] requestedTypes = Arrays.stream(typesCsv.split(";"))
                    .map(String::trim)
                    .filter(value -> !value.isEmpty())
                    .toArray(String[]::new);
            if (requestedTypes.length != columns.length) {
                throw new IllegalArgumentException(
                        "Le nombre de types doit égaler le nombre de colonnes. Ex: \"TXT;NUM\"");
            }
            comparisonTypes = new Comparateur.Type[requestedTypes.length];
            for (int i = 0; i < requestedTypes.length; i++) {
                String normalizedType = requestedTypes[i].trim().toUpperCase();
                if (normalizedType.equals("NUM"))
                    comparisonTypes[i] = Comparateur.Type.NUM;
                else if (normalizedType.equals("TXT"))
                    comparisonTypes[i] = Comparateur.Type.TXT;
                else if (normalizedType.equals("AUTO") || normalizedType.isEmpty())
                    comparisonTypes[i] = Comparateur.Type.AUTO;
                else
                    throw new IllegalArgumentException("Type inconnu: " + requestedTypes[i] + " (attendu NUM/TXT/AUTO)");
            }
        }

        this.comparator = new Comparateur(columnIndices, comparisonTypes);
        this.cache = new String[M][header.length];
    }

    /**
     * Tri le fichier CSV en utilisant un tri externe (toutes les passes).
     *
     * Étapes :
     * - Génère les fragments initiaux (niveau 0).
     * - Puis fusionne par groupes de (M-1) fragments, niveau par niveau,
     * jusqu'à obtenir un seul fragment (globalement trié).
     */
    public void sort() throws IOException {
        int totalTuples = createInitialFragments(); // crée fragment_0_0.csv, fragment_0_1.csv, ...
        int fragmentCount = (totalTuples + M - 1) / M; // ceil(totalTuples / M)

        System.out.println("[Tri externe] Niveau 0 généré.");
        System.out.println(" - N-uplets lus   : " + totalTuples);
        System.out.println(" - Taille M       : " + M);
        System.out.println(" - #fragments     : " + fragmentCount);

        if (fragmentCount == 0)
            return; // rien à faire

        int level = 0;
        int currentFragmentCount = fragmentCount;

        // Passes successives de fusion jusqu'à 1 fragment
        while (currentFragmentCount > 1) {
            int producedFragmentCount = 0;

            // Fusion par groupes de (M-1) fragments
            for (int startIndex = 0; startIndex < currentFragmentCount; startIndex += (M - 1)) {
                int groupSize = Math.min(M - 1, currentFragmentCount - startIndex);
                // fragment_{level}_{startIndex .. startIndex+groupSize-1} -> fragment_{level+1}_{producedFragmentCount}
                mergeGroup(level, startIndex, groupSize, producedFragmentCount);
                producedFragmentCount++;
            }

            System.out.println("[Fusion] Niveau " + (level + 1) + " : " + producedFragmentCount + " fragment(s) créé(s).");

            // (Optionnel) Nettoyage : supprimer les fragments du niveau courant
            deleteLevelFragments(level, currentFragmentCount);

            // Passer au niveau suivant
            level++;
            currentFragmentCount = producedFragmentCount;

        }

        System.out.println("[Terminé] Fichier trié : " + getFragmentName(level, 0));
        ensureOutputDir();
        Path finalFragment = Paths.get(getFragmentName(level, 0));
        Path finalOutput = outputDir.resolve("sorted.csv");
        Files.copy(finalFragment, finalOutput, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("[Sortie] Fichier final : " + finalOutput.toString());
    }

    /**
     * Supprime les fragments d'un niveau avec journalisation et quelques
     * tentatives.
     * 
     * @param level le niveau des fragments à supprimer
     * @param fragmentCount  le nombre de fragments à supprimer
     */
    private void deleteLevelFragments(int level, int fragmentCount) {
        for (int i = 0; i < fragmentCount; i++) {
            File temporaryFragment = new File(getFragmentName(level, i));
            boolean deleted = false;
            for (int attempt = 0; attempt < 3 && temporaryFragment.exists(); attempt++) {
                deleted = temporaryFragment.delete();
                if (deleted)
                    break;
                // légère pause + GC pour éviter un verrouillage transitoire sous Windows
                System.gc();
                try {
                    Thread.sleep(5);
                } catch (InterruptedException ignore) {
                }
            }
            if (!deleted && temporaryFragment.exists()) {
                System.out.println("[WARN] Non supprimé: " + temporaryFragment.getAbsolutePath()
                        + " (exists=" + temporaryFragment.exists()
                        + ", canWrite=" + temporaryFragment.canWrite() + ")");
            }
        }
    }

    /**
     * tri le cache entre les indices [0,(taille-1)]
     * <p>
     * - Arrays.sort(array,0,size ,comparator) permet de trier une partie d'un
     * tableau
     * </p>
     * 
     * @param size le nombre d'éléments à trier (<= M)
     */
    private void sortCache(int size) {
        Arrays.sort(cache, 0, size, comparator);
    }

    /**
     * écrit une ligne dans un fichier CSV pour les stocker les valeurs
     * 
     * @param writer      le FileWriter du fichier CSV
     * @param values le nuplet (tableau de String)
     * @throws IOException si une erreur d'écriture dans le fichier se produit
     */
    private static void writeCsvLine(FileWriter writer, String[] values) throws IOException {
        StringBuilder lineBuilder = new StringBuilder();

        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                lineBuilder.append(';');
            }
            String value = (values[i] == null) ? "" : values[i];
            lineBuilder.append(value);
        }
        lineBuilder.append('\n');

        writer.append(lineBuilder);
    }

    /**
     * sauvegarde le contenu du cache[0,size-1] dans un fichier CSV
     * (avec taille <= M)
     * 
     * Etapes:
     * -
     * 
     * @param path   le chemin du fichier CSV
     * @param header la liste des noms de colonnes du fichier CSV
     * @param size le nombre d'éléments à sauvegarder (<= M)
     * @throws IOException              si une erreur d'écriture dans le fichier se
     *                                  produit
     * @throws IllegalArgumentException si taille n'est pas dans l'intervalle [0,M]
     */
    private void saveCache(String path, String[] header, int size) throws IOException {

        if (size < 0 || size > M) {
            throw new IllegalArgumentException("taille doit etre dans l'intervalle [0, M]");
        }
        try (FileWriter writer = new FileWriter(path)) {
            // Ecrire Entete
            writeCsvLine(writer, header);

            // Ecrire premeir n(taille) ligne
            for (int i = 0; i < size; i++) {
                if (cache[i] != null) {
                    writeCsvLine(writer, cache[i]);
                }
            }
        }
    }

    /**
     * Crée les fragments initiaux triés à partir du fichier CSV initial.
     * Chaque fragment est un fichier CSV contenant au plus M lignes triées.
     * 
     * @return le nombre TOTAL de n-uplets lus (hors entête)
     * @throws IOException si une erreur de lecture ou d'écriture se produit
     */
    private int createInitialFragments() throws IOException {
        int totalTuples = 0; // demandé par l'énoncé Q9
        int cacheSize = 0; // nb d'éléments actuellement dans le cache
        int fragmentNumber = 0; // fragment_0_{fragmentNumber}.csv

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(this.path), StandardCharsets.UTF_8))) {

            reader.readLine(); // sauter l'entête

            String line;
            while ((line = reader.readLine()) != null) {
                cache[cacheSize] = parseCsvLine(line);
                cacheSize++;
                totalTuples++;

                if (cacheSize == M) {
                    sortCache(cacheSize);
                    String fragmentName = getFragmentName(0, fragmentNumber++);
                    saveCache(fragmentName, header, cacheSize);
                    cacheSize = 0;
                }
            }

            if (cacheSize > 0) {
                sortCache(cacheSize);
                String fragmentName = getFragmentName(0, fragmentNumber++);
                saveCache(fragmentName, header, cacheSize);
            }
        }

        return totalTuples;
    }

    /**
     * Fusionne un groupe de fragments:
     * fragment_{level}_{startIndex} .. fragment_{level}_{startIndex+fragmentCount-1}
     * en un seul fragment:
     * fragment_{level+1}_{outputIndex}
     *
     * Hypothèse locale : nombre <= M-1 (cache[M-1] sert de tampon).
     *
     * @param level   le niveau des fragments d'entrée
     * @param startIndex    l'indice du premier fragment d'entrée à fusionner
     * @param fragmentCount   le nombre de fragments à fusionner (<= M-1)
     * @param outputIndex l'indice du fragment de sortie au niveau (niveau+1)
     * @return 1 si au moins un n-uplet a été écrit, 0 sinon
     * @throws IOException en cas d'erreur d'E/S
     */
    private int mergeGroup(int level, int startIndex, int fragmentCount, int outputIndex) throws IOException {
        if (fragmentCount <= 0)
            return 0;
        if (fragmentCount > M - 1)
            throw new IllegalArgumentException("nombre doit être ≤ M-1");

        // 1) Ouvrir les fragments d'entrée
        BufferedReader[] readers = new BufferedReader[fragmentCount];
        try {
            for (int j = 0; j < fragmentCount; j++) {
                String inputFragmentName = getFragmentName(level, startIndex + j);
                readers[j] = new BufferedReader(new InputStreamReader(new FileInputStream(inputFragmentName), StandardCharsets.UTF_8));
            }

            // 2) Préparer la sortie
            String outputFragmentName = getFragmentName(level + 1, outputIndex);
            try (FileWriter writer = new FileWriter(outputFragmentName)) {

                // Écrire l’entête en sortie
                writeCsvLine(writer, header);

                // 3) Charger le premier n-uplet de chaque entrée dans cache[0..fragmentCount-1]
                for (int j = 0; j < fragmentCount; j++) {
                    readers[j].readLine(); // sauter l’entête du fragment d’entrée
                    String line = readers[j].readLine();
                    cache[j] = (line == null) ? null : parseCsvLine(line);
                }

                // 4) Boucle de fusion
                boolean wroteTuple = false;
                while (true) {
                    int minIndex = -1;
                    for (int j = 0; j < fragmentCount; j++) {
                        if (cache[j] == null)
                            continue;
                        if (minIndex == -1 || comparator.compare(cache[j], cache[minIndex]) < 0) {
                            minIndex = j;
                        }
                    }
                    if (minIndex == -1)
                        break; // toutes les entrées sont épuisées

                    // Utiliser la dernière case du cache (index M-1) comme tampon
                    cache[M - 1] = cache[minIndex];

                    // Écrire le n-uplet minimal
                    writeCsvLine(writer, cache[M - 1]);
                    wroteTuple = true;

                    // Avancer dans la source du minimum
                    String line = readers[minIndex].readLine();
                    cache[minIndex] = (line == null) ? null : parseCsvLine(line);
                }

                return wroteTuple ? 1 : 0;
            }
        } finally {
            // 5) Fermer les entrées et nettoyer le cache utilisé
            for (int j = 0; j < fragmentCount; j++) {
                if (readers[j] != null) {
                    try {
                        readers[j].close();
                    } catch (IOException ignore) {
                    }
                }
            }
            for (int j = 0; j < Math.min(fragmentCount + 1, M); j++)
                cache[j] = null;
        }
    }

    private static Path createRunDir() {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        Path directory = Paths.get("tmp", "fragments", "run_" + timestamp);
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new RuntimeException("Impossible de créer le dossier run: " + directory, e);
        }
        return directory;
    }

    private static void ensureOutputDir() {
        try {
            Files.createDirectories(Paths.get("output"));
        } catch (IOException e) {
            throw new RuntimeException("Impossible de créer le dossier output/", e);
        }
    }

    public String toString() {
        return Arrays.toString(this.cache);
    }

    /**
     * Nom du fichier fragment pour un niveau et un numéro donné
     * 
     * @param level le niveau de fusion
     * @param fragmentNumber le numéro du fragment
     * @return le nom du fichier fragment
     */
    private String getFragmentName(int level, int fragmentNumber) {
        return runDir.resolve(String.format("fragment_%s_%s.csv", level, fragmentNumber)).toString();
    }

    /**
     * Convertit une ligne CSV en un nuplet (tableau de String)
     * 
     * @param line la ligne CSV
     * @return le nuplet (tableau de String)
     */
    public static String[] parseCsvLine(String line) {
        String[] values = line.split(";", -1);
        for (int i = 0; i < values.length; i++)
            values[i] = values[i].trim();
        return values;
    }

    public static void main(String[] args) throws Exception {

        // === test du comparateur ===
        // testComparator();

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
                .allMatch(value -> value.equalsIgnoreCase("TXT") || value.equalsIgnoreCase("NUM") || value.equalsIgnoreCase("AUTO"));

        if (looksLikeTypesOnly) {
            throw new IllegalArgumentException(
                    "2e argument doit être la liste des colonnes, pas les types.\n" +
                            "Ex: java ... data.csv \"REG;COM\" \"TXT;TXT\"");
        }

        String typesCsv = (args.length >= 3) ? args[2] : null; // null => AUTO

        TriExterne sorter = new TriExterne(inputPath, columns, typesCsv);

        sorter.sort();

        System.out.println("Temps d'éxécution : " + (System.currentTimeMillis() - startTime) + "ms");

    }

    /**
     * Q4: Teste le comparateur avec une colonne (COM) puis avec deux colonnes (REG,
     * COM).
     */
    public static void testComparator() {
        String[] header = "CODREG;REG;CODDEP;CODARR;CODCAN;CODCOM;COM;PMUN;PCAP;PTOT".split(";");

        // deux lignes de données
        String[] tuple1 = "84;Auvergne-Rhône-Alpes;01;1;04;009;Andert-et-Condon;326;9;335".split(";");
        String[] tuple2 = "84;Auvergne-Rhône-Alpes;01;1;10;010;Anglefort;1105;17;1122".split(";");

        // --- Test avec une colonne (COM) ---
        int comColumnIndex = -1;
        for (int i = 0; i < header.length; i++) {
            if (header[i].equals("COM")) {
                comColumnIndex = i;
                break;
            }
        }
        Comparateur comparator1 = new Comparateur(new int[] { comColumnIndex });
        int result1 = comparator1.compare(tuple1, tuple2);
        System.out.println(
                "Comparaison avec COM : " + tuple1[comColumnIndex] + (result1 < 0 ? " < " : result1 > 0 ? " > " : " == ") + tuple2[comColumnIndex]);

        // --- Test avec deux colonnes (REG puis COM) ---
        int regColumnIndex = -1;
        for (int i = 0; i < header.length; i++) {
            if (header[i].equals("REG")) {
                regColumnIndex = i;
                break;
            }
        }
        Comparateur comparator2 = new Comparateur(new int[] { regColumnIndex, comColumnIndex });
        int result2 = comparator2.compare(tuple1, tuple2);
        System.out.println("Comparaison avec REG, COM : "
                + tuple1[regColumnIndex] + " / " + tuple1[comColumnIndex]
                + (result2 < 0 ? " < " : result2 > 0 ? " > " : " == ")
                + tuple2[regColumnIndex] + " / " + tuple2[comColumnIndex]);
    }

}
