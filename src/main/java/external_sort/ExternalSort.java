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

/**
 * Sorts semicolon-separated CSV files using disk-backed merge sort.
 * Initial fragments contain at most M data rows. Each merge combines at most
 * M - 1 fragments, reserving the last cache slot for the output tuple.
 *
 * @author Erkin Tunc BOYA
 * @version 1.15
 * @since 2025-10-01
 */
public class ExternalSort {

    // ----- Fields -----

    // Cache capacity in rows; M must be at least 3 for merging to progress.
    public static int M = 10;
    public final String[][] cache;
    public final String path;
    public final String[] header;
    public final Comparateur comparator;

    private final Path runDir;
    private final Path outputDir;

    // ----- Constructors -----

    public ExternalSort(String path, String[] columns) throws IOException {
        this(path, columns, null); // null selects AUTO for all columns.
    }

    /**
     * Prepares the sorter using the CSV header and the requested column order.
     * Creates the run directory and allocates a cache of M rows.
     *
     * @param path     path to the input CSV file
     * @param columns  column names in decreasing order of priority
     * @param typesCsv semicolon-separated NUM, TXT or AUTO modes; null or blank
     *                 selects AUTO
     * @throws IOException              if the input cannot be read or contains no
     *                                  header
     * @throws IllegalArgumentException if the number of modes is incorrect or a
     *                                  mode is unknown
     * @throws RuntimeException         if a requested column is missing or the run
     *                                  directory cannot be created
     */
    public ExternalSort(String path, String[] columns, String typesCsv) throws IOException {
        this.path = path;
        this.header = readHeader(path);

        this.runDir = createRunDir();
        this.outputDir = Paths.get("output");

        int[] columnIndices = resolveColumnIndices(columns);
        Comparateur.Type[] comparisonTypes = resolveComparisonTypes(columns, typesCsv);

        this.comparator = new Comparateur(columnIndices, comparisonTypes);
        this.cache = new String[M][header.length];
    }

    // --- Helper Methods ---

    /**
     * Reads the UTF-8 header without trimming column names or dropping empty
     * fields.
     *
     * @param path path to the input CSV file
     * @return column names in file order
     * @throws IOException if the file cannot be read or has no first line
     */
    private static String[] readHeader(String path) throws IOException {
        try (BufferedReader headerReader = new BufferedReader(
                new InputStreamReader(new FileInputStream(path), StandardCharsets.UTF_8))) {
            String headerLine = headerReader.readLine();

            if (headerLine == null) {
                throw new IOException("Fichier CSV vide: " + path);
            }

            return headerLine.split(";", -1);
        }
    }

    /**
     * Maps requested names to their first matching header positions.
     * Matching is exact and the requested priority order is preserved.
     *
     * @param columns column names to resolve
     * @return zero-based column indices in the requested order
     * @throws RuntimeException if a column is not found
     */
    private int[] resolveColumnIndices(String[] columns) {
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

        return columnIndices;
    }

    /**
     * Resolves one comparison mode per requested column.
     * Explicit modes are case-insensitive; empty entries are ignored.
     *
     * @param columns  requested sorting columns
     * @param typesCsv semicolon-separated modes, or null or blank for AUTO
     * @return comparison modes in column priority order
     * @throws IllegalArgumentException if the mode count differs from the column
     *                                  count
     *                                  or a mode is unknown
     */
    private static Comparateur.Type[] resolveComparisonTypes(
            String[] columns, String typesCsv) {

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
                    throw new IllegalArgumentException(
                            "Type inconnu: " + requestedTypes[i] + " (attendu NUM/TXT/AUTO)");
            }
        }

        return comparisonTypes;
    }

    // ----- Sorting Logic -----

    /**
     * Sorts the input in bounded-size fragments and writes output/sorted.csv.
     * Replaces an existing output file when data rows are present. A header-only
     * input leaves the output untouched. The input file is not modified.
     *
     * @throws IOException if reading, merging or writing fails
     */
    public void sort() throws IOException {
        int totalTuples = createInitialFragments();
        int fragmentCount = (totalTuples + M - 1) / M;

        System.out.println("[Tri externe] Niveau 0 généré.");
        System.out.println(" - N-uplets lus   : " + totalTuples);
        System.out.println(" - Taille M       : " + M);
        System.out.println(" - #fragments     : " + fragmentCount);

        if (fragmentCount == 0)
            return;

        int finalLevel = mergeAllFragments(fragmentCount);

        writeFinalOutput(finalLevel);
    }

    // --- Helper Methods ---

    /**
     * Merges successive levels until only one sorted fragment remains.
     * Deletes the previous level after each completed merge pass, when possible.
     *
     * @param fragmentCount number of initial fragments (at least one)
     * @return level containing the final sorted fragment
     * @throws IOException if a merge fails
     */
    private int mergeAllFragments(int fragmentCount) throws IOException {
        int level = 0;
        int currentFragmentCount = fragmentCount;

        while (currentFragmentCount > 1) {
            int producedFragmentCount = 0;

            // Reserve one cache slot for output, leaving M - 1 input slots.
            for (int startIndex = 0; startIndex < currentFragmentCount; startIndex += (M - 1)) {
                int groupSize = Math.min(M - 1, currentFragmentCount - startIndex);

                mergeGroup(level, startIndex, groupSize, producedFragmentCount);
                producedFragmentCount++;
            }

            System.out.println(
                    "[Fusion] Niveau " + (level + 1) + " : " + producedFragmentCount + " fragment(s) créé(s).");

            deleteLevelFragments(level, currentFragmentCount);

            level++;
            currentFragmentCount = producedFragmentCount;
        }

        return level;
    }

    private void writeFinalOutput(int level) throws IOException {
        System.out.println("[Terminé] Fichier trié : " + getFragmentName(level, 0));

        ensureOutputDir();

        Path finalFragment = Paths.get(getFragmentName(level, 0));
        Path finalOutput = outputDir.resolve("sorted.csv");

        Files.copy(finalFragment, finalOutput, StandardCopyOption.REPLACE_EXISTING);

        System.out.println("[Sortie] Fichier final : " + finalOutput.toString());
    }

    // ----- Initial Fragment Creation -----

    /**
     * Reads data rows in batches of at most M and writes sorted level-zero
     * fragments.
     * The header is excluded from the row count and written to each fragment.
     *
     * @return total number of data rows read
     * @throws IOException if the input or a fragment cannot be read or written
     */
    private int createInitialFragments() throws IOException {
        int totalTuples = 0;
        int cacheSize = 0;
        int fragmentNumber = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(this.path), StandardCharsets.UTF_8))) {

            reader.readLine(); // The header is stored separately from data rows.

            String line;
            while ((line = reader.readLine()) != null) {
                cache[cacheSize] = parseCsvLine(line);
                cacheSize++;
                totalTuples++;

                if (cacheSize == M) {
                    saveSortedFragment(cacheSize, fragmentNumber++);
                    cacheSize = 0;
                }
            }

            if (cacheSize > 0) {
                saveSortedFragment(cacheSize, fragmentNumber++);
            }
        }

        return totalTuples;
    }

    // --- Helper Methods ---

    private void saveSortedFragment(int cacheSize, int fragmentNumber) throws IOException {
        sortCache(cacheSize);
        String fragmentName = getFragmentName(0, fragmentNumber);
        saveCache(fragmentName, header, cacheSize);
    }

    private void sortCache(int size) {
        Arrays.sort(cache, 0, size, comparator);
    }

    /**
     * Writes the header and non-null rows from the occupied cache prefix.
     *
     * @param path   destination CSV file
     * @param header column names to write first
     * @param size   number of cache slots to inspect, from 0 to M inclusive
     * @throws IllegalArgumentException if size is outside the permitted range
     * @throws IOException              if writing fails
     */
    private void saveCache(String path, String[] header, int size) throws IOException {

        if (size < 0 || size > M) {
            throw new IllegalArgumentException("taille doit etre dans l'intervalle [0, M]");
        }
        try (FileWriter writer = new FileWriter(path)) {
            writeCsvLine(writer, header);

            for (int i = 0; i < size; i++) {
                if (cache[i] != null) {
                    writeCsvLine(writer, cache[i]);
                }
            }
        }
    }

    // ----- Fragment Merging -----

    /**
     * Merges consecutive sorted fragments from one level into the next level.
     * At most M - 1 input fragments are allowed because the last cache slot
     * is reserved for output. Readers are closed even if merging fails.
     *
     * @param level         input fragment level
     * @param startIndex    index of the first input fragment
     * @param fragmentCount number of input fragments
     * @param outputIndex   index of the resulting fragment at the next level
     * @return 1 if at least one data row was written, otherwise 0
     * @throws IllegalArgumentException if fragmentCount exceeds M - 1
     * @throws IOException              if reading or writing fails
     */
    private int mergeGroup(int level, int startIndex, int fragmentCount, int outputIndex) throws IOException {
        if (fragmentCount <= 0)
            return 0;

        if (fragmentCount > M - 1)
            throw new IllegalArgumentException("nombre doit être ≤ M-1");

        BufferedReader[] readers = new BufferedReader[fragmentCount];

        try {
            openFragmentReaders(readers, level, startIndex);

            String outputFragmentName = getFragmentName(level + 1, outputIndex);

            try (FileWriter writer = new FileWriter(outputFragmentName)) {
                writeCsvLine(writer, header);
                loadFirstTuples(readers);

                return mergeTuples(readers, writer);
            }
        } finally {
            closeReadersAndClearCache(readers);
        }
    }

    // --- Helper Methods ---

    private void openFragmentReaders(
            BufferedReader[] readers, int level, int startIndex)
            throws IOException {

        for (int j = 0; j < readers.length; j++) {
            String inputFragmentName = getFragmentName(level, startIndex + j);

            readers[j] = new BufferedReader(
                    new InputStreamReader(
                            new FileInputStream(inputFragmentName),
                            StandardCharsets.UTF_8));
        }
    }

    private void loadFirstTuples(BufferedReader[] readers) throws IOException {
        for (int j = 0; j < readers.length; j++) {
            readers[j].readLine(); // Each fragment repeats the header.

            String line = readers[j].readLine();
            cache[j] = (line == null) ? null : parseCsvLine(line);
        }
    }

    /**
     * Writes the smallest available tuple, then advances only its source reader.
     * Assumes each input fragment is sorted and its first tuple is in the cache.
     *
     * @param readers input readers positioned after the currently cached tuples
     * @param writer  output writer with the header already written
     * @return 1 if any tuple was written, otherwise 0
     * @throws IOException if reading or writing fails
     */
    private int mergeTuples(BufferedReader[] readers, FileWriter writer)
            throws IOException {

        boolean wroteTuple = false;

        while (true) {
            int minIndex = findMinIndex(readers.length);

            if (minIndex == -1)
                break;

            // Reserve the final cache slot for the output tuple.
            cache[M - 1] = cache[minIndex];

            writeCsvLine(writer, cache[M - 1]);
            wroteTuple = true;

            // Only the source of the emitted tuple needs a new row.
            String line = readers[minIndex].readLine();
            cache[minIndex] = (line == null) ? null : parseCsvLine(line);
        }

        return wroteTuple ? 1 : 0;
    }

    /**
     * Finds the smallest non-null tuple among the active input slots.
     * On equal keys, keeps the earlier fragment to preserve merge stability.
     *
     * @param fragmentCount number of active input slots to inspect
     * @return index of the minimum tuple, or -1 if all inputs are exhausted
     */
    private int findMinIndex(int fragmentCount) {
        int minIndex = -1;

        for (int j = 0; j < fragmentCount; j++) {
            if (cache[j] == null)
                continue;

            if (minIndex == -1 || comparator.compare(cache[j], cache[minIndex]) < 0) {
                minIndex = j;
            }
        }

        return minIndex;
    }

    private void closeReadersAndClearCache(BufferedReader[] readers) {
        for (int j = 0; j < readers.length; j++) {
            if (readers[j] != null) {
                try {
                    readers[j].close();
                } catch (IOException ignore) {
                }
            }
        }

        for (int j = 0; j < Math.min(readers.length + 1, M); j++)
            cache[j] = null;
    }

    // ----- CSV Utilities -----

    /**
     * Splits a semicolon-separated line, preserves empty fields and trims values.
     * Quoted fields containing semicolons are not supported.
     *
     * @param line CSV data row
     * @return field values in their original order
     */
    public static String[] parseCsvLine(String line) {
        String[] values = line.split(";", -1);
        for (int i = 0; i < values.length; i++)
            values[i] = values[i].trim();
        return values;
    }

    /**
     * Writes a semicolon-separated row followed by a newline.
     * Null fields are written as empty values; no CSV quoting is applied.
     *
     * @param writer destination writer
     * @param values row to write
     * @throws IOException if writing fails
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

    // ----- File and Directory Management -----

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

    private String getFragmentName(int level, int fragmentNumber) {
        return runDir.resolve(String.format("fragment_%s_%s.csv", level, fragmentNumber)).toString();
    }

    /**
     * Attempts to delete each fragment from a completed merge level up to three
     * times.
     * Logs a warning if a fragment remains on disk.
     *
     * @param level         merge level to clean up
     * @param fragmentCount number of fragments in that level
     */
    private void deleteLevelFragments(int level, int fragmentCount) {
        for (int i = 0; i < fragmentCount; i++) {
            File temporaryFragment = new File(getFragmentName(level, i));
            boolean deleted = false;
            for (int attempt = 0; attempt < 3 && temporaryFragment.exists(); attempt++) {
                deleted = temporaryFragment.delete();
                if (deleted)
                    break;
                // Retry after a short pause and GC to mitigate transient Windows file locks.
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

    // ----- Object Representation -----

    public String toString() {
        return Arrays.toString(this.cache);
    }

    // ----- Comparator Demonstration -----

    /**
     * Demonstrates comparison by COM, then by REG and COM, using sample rows.
     */
    public static void testComparator() {
        String[] header = "CODREG;REG;CODDEP;CODARR;CODCAN;CODCOM;COM;PMUN;PCAP;PTOT".split(";");

        String[] tuple1 = "84;Auvergne-Rhône-Alpes;01;1;04;009;Andert-et-Condon;326;9;335".split(";");
        String[] tuple2 = "84;Auvergne-Rhône-Alpes;01;1;10;010;Anglefort;1105;17;1122".split(";");

        // Compare by COM.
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
                "Comparaison avec COM : " + tuple1[comColumnIndex]
                        + (result1 < 0 ? " < " : result1 > 0 ? " > " : " == ") + tuple2[comColumnIndex]);

        // Compare by REG, then COM.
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
