package external_sort;

import console.Terminal;

import java.io.*;
import java.util.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import java.nio.charset.StandardCharsets;

/**
 * Sorts semicolon-separated CSV files using disk-backed merge sort.
 * Initial fragments contain at most {@code cacheCapacity} data rows.
 * Each merge combines at most {@code cacheCapacity - 1} fragments,
 * reserving the last cache slot for the output tuple.
 * Each sorter has its own run directory, but all sorters share the final
 * output path. Concurrent sorting is therefore not supported.
 *
 * @author Erkin Tunc BOYA
 * @since 2025-10-01
 */
public class ExternalSort {

    // --------------- Constants ---------------

    // At least three cache slots are needed to merge two inputs and hold one output tuple.
    private static final int DEFAULT_CACHE_CAPACITY = 10;
    private static final int MIN_CACHE_CAPACITY = 3;

    private static final int MAX_DELETE_ATTEMPTS = 3;
    private static final int DELETE_RETRY_DELAY_MS = 5;

    private static final int NOT_FOUND = -1;
    private static final int INITIAL_FRAGMENT_LEVEL = 0;
    private static final int KEEP_TRAILING_EMPTY_FIELDS = -1;

    private static final String CSV_SEPARATOR = ";";
    private static final String RUN_DIRECTORY_PREFIX = "run_";
    private static final String FRAGMENT_FILE_PATTERN = "fragment_%s_%s.csv";
    private static final String OUTPUT_FILE_NAME = "sorted.csv";

    private static final Path FRAGMENTS_DIRECTORY = Paths.get("tmp", "fragments");
    private static final Path OUTPUT_DIRECTORY = Paths.get("output");

    // --------------- Fields ---------------

    private final int cacheCapacity;
    private final String[][] cache;
    private final String path;
    private final String[] header;
    private final Comparateur comparator;

    private final Path runDir;
    private final Path outputDir;

    // --------------- Constructors ---------------

    public ExternalSort(String path, String[] columns) throws IOException {
        this(path, columns, null);
    }

    public ExternalSort(String path, String[] columns, String typesCsv)
            throws IOException {
        this(path, columns, typesCsv, DEFAULT_CACHE_CAPACITY);
    }

    /**
     * Initializes the sorter with a fixed cache capacity.
     * At least three slots are required to allow merging to progress.
     *
     * @param path          input CSV file path
     * @param columns       sorting columns in priority order
     * @param typesCsv      comparison modes; null or blank selects AUTO
     * @param cacheCapacity maximum number of rows in the cache
     * @throws IllegalArgumentException if the capacity is below 3 or the
     *                                  comparison mode configuration is invalid
     * @throws IOException if the input cannot be read or is empty
     * @throws RuntimeException if a requested column is unknown or the
     *                          run directory cannot be created
     */
    public ExternalSort(String path, String[] columns,
            String typesCsv, int cacheCapacity) throws IOException {

        if (cacheCapacity < MIN_CACHE_CAPACITY) {
            throw new IllegalArgumentException("Cache capacity must be at least 3");
        }

        this.cacheCapacity = cacheCapacity;
        this.path = path;
        this.header = readHeader(path);

        this.runDir = createRunDir();
        this.outputDir = OUTPUT_DIRECTORY;

        int[] columnIndices = resolveColumnIndices(columns);
        Comparateur.Type[] comparisonTypes = resolveComparisonTypes(columns, typesCsv);

        this.comparator = new Comparateur(columnIndices, comparisonTypes);
        this.cache = new String[cacheCapacity][header.length];
    }

    // ------- Helper Methods -------

    /**
     * Reads the UTF-8 header, preserving whitespace and empty column names.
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
                throw new IOException("Empty CSV file: " + path);
            }

            return headerLine.split(CSV_SEPARATOR, KEEP_TRAILING_EMPTY_FIELDS);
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
            columnIndices[i] = NOT_FOUND;

            for (int j = 0; j < header.length; j++) {
                if (header[j].equals(columns[i])) {
                    columnIndices[i] = j;
                    break;
                }
            }

            if (columnIndices[i] == NOT_FOUND)
                throw new RuntimeException("Unknown column in CSV header: " + columns[i]);
        }

        return columnIndices;
    }

    /**
     * Resolves the comparison mode for each sorting column.
     * Defaults to AUTO for null or blank configurations.
     * Otherwise, trims mode names, ignores empty entries and matches
     * supported modes without regard to case.
     *
     * @param columns  sorting columns
     * @param typesCsv semicolon-separated comparison modes
     * @return comparison modes in column order
     * @throws IllegalArgumentException if the number of types does not match
     *                                  the number of columns or a mode is unknown
     */
    private static Comparateur.Type[] resolveComparisonTypes(
            String[] columns, String typesCsv) {

        if (typesCsv == null || typesCsv.trim().isEmpty()) {
            Comparateur.Type[] comparisonTypes = new Comparateur.Type[columns.length];
            Arrays.fill(comparisonTypes, Comparateur.Type.AUTO);
            return comparisonTypes;
        }

        String[] requestedTypes = Arrays.stream(typesCsv.split(CSV_SEPARATOR))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toArray(String[]::new);

        if (requestedTypes.length != columns.length) {
            throw new IllegalArgumentException(
                    "The number of comparison modes must match the number of columns. Example: \"TXT;NUM\"");
        }

        Comparateur.Type[] comparisonTypes = new Comparateur.Type[requestedTypes.length];

        for (int i = 0; i < requestedTypes.length; i++) {
            String normalizedType = requestedTypes[i].toUpperCase();

            comparisonTypes[i] = switch (normalizedType) {
                case "NUM" -> Comparateur.Type.NUM;
                case "TXT" -> Comparateur.Type.TXT;
                case "AUTO" -> Comparateur.Type.AUTO;
                default -> throw new IllegalArgumentException(
                        "Unknown comparison mode: " + requestedTypes[i] + " (expected NUM/TXT/AUTO)");
            };
        }

        return comparisonTypes;
    }

    // --------------- Accessors ---------------

    String getPath() {
        return path;
    }

    String[] getHeader() {
        return header.clone();
    }

    int getCacheCapacity() {
        return cache.length;
    }

    int getCacheColumnCount() {
        return cache[0].length;
    }

    Comparateur getComparator() {
        return comparator;
    }

    Path getRunDir() {
        return runDir;
    }

    // --------------- Sorting Logic ---------------

    /**
     * Sorts the input in bounded-size fragments and writes {@code output/sorted.csv}.
     * Replaces an existing output file when data rows are present.
     * A header-only input leaves the output untouched.
     * The input and output must refer to different files to preserve the input.
     *
     * @throws IOException if reading, merging or writing fails
     * @throws RuntimeException if the output directory cannot be created
     */
    public void sort() throws IOException {
        int totalTuples = createInitialFragments();
        int fragmentCount = (totalTuples + cacheCapacity - 1) / cacheCapacity;

        Terminal.info("[1/3] Run generation");
        System.out.printf(Locale.ROOT, "Records processed : %,d%n", totalTuples);
        System.out.println("Cache capacity    : " + cacheCapacity + " rows");
        System.out.printf(Locale.ROOT, "Initial fragments : %,d%n", fragmentCount);

        if (fragmentCount == 0) {
            Terminal.warning("No data rows found. Existing output left unchanged.");
            return;
        }

        System.out.println();
        Terminal.info("[2/3] Multi-way merge");

        int finalLevel = mergeAllFragments(fragmentCount);

        writeFinalOutput(finalLevel);
    }

    // ------- Helper Methods -------

    /**
     * Merges successive levels until only one sorted fragment remains.
     * Deletes the previous level after each completed merge pass, when possible.
     *
     * @param fragmentCount number of initial fragments (at least one)
     * @return level containing the final sorted fragment
     * @throws IOException if a merge fails
     */
    private int mergeAllFragments(int fragmentCount) throws IOException {
        int level = INITIAL_FRAGMENT_LEVEL;
        int currentFragmentCount = fragmentCount;

        while (currentFragmentCount > 1) {
            int producedFragmentCount = 0;

            // Reserve one cache slot for output, leaving cacheCapacity - 1 input slots.
            for (int startIndex = 0; startIndex < currentFragmentCount; startIndex += (cacheCapacity - 1)) {
                int groupSize = Math.min(cacheCapacity - 1, currentFragmentCount - startIndex);

                mergeGroup(level, startIndex, groupSize, producedFragmentCount);
                producedFragmentCount++;
            }

            System.out.printf(Locale.ROOT, "Pass %d: %,d -> %,d fragments%n",
                    level + 1, currentFragmentCount, producedFragmentCount);

            deleteLevelFragments(level, currentFragmentCount);

            level++;
            currentFragmentCount = producedFragmentCount;
        }

        return level;
    }

    /**
     * Copies the final sorted fragment to the output directory, replacing
     * any existing output file. The original fragment remains on disk.
     *
     * @param level level containing the final sorted fragment
     * @throws IOException if copying fails
     * @throws RuntimeException if the output directory cannot be created
     */
    private void writeFinalOutput(int level) throws IOException {
        Path finalFragment = getFragmentPath(level, 0);

        ensureOutputDir();

        Path finalOutput = outputDir.resolve(OUTPUT_FILE_NAME);

        Files.copy(finalFragment, finalOutput, StandardCopyOption.REPLACE_EXISTING);

        System.out.println();
        Terminal.success("[3/3] Sorting completed");
        System.out.println("Merge passes      : " + level);
        System.out.println("Final fragment    : " + finalFragment);
        System.out.println("Output file       : " + finalOutput);
    }

    // --------------- Initial Fragment Creation ---------------

    /**
     * Reads data rows in batches of at most {@code cacheCapacity} rows
     * and writes sorted level-zero fragments.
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

            reader.readLine(); // Skip the header already stored by the constructor.

            String line;
            while ((line = reader.readLine()) != null) {
                cache[cacheSize] = parseCsvLine(line);
                cacheSize++;
                totalTuples++;

                if (cacheSize == cacheCapacity) {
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

    // ------- Helper Methods -------

    private void saveSortedFragment(int cacheSize, int fragmentNumber) throws IOException {
        sortCache(cacheSize);
        Path fragmentPath = getFragmentPath(INITIAL_FRAGMENT_LEVEL, fragmentNumber);
        saveCache(fragmentPath, header, cacheSize);
    }

    private void sortCache(int size) {
        Arrays.sort(cache, 0, size, comparator);
    }

    /**
     * Writes the header and non-null rows from the specified cache prefix in UTF-8.
     *
     * @param path   destination CSV file
     * @param header column names to write first
     * @param size   number of cache slots to inspect, from 0 to
     *               {@code cacheCapacity} inclusive
     * @throws IllegalArgumentException if size is outside the permitted range
     * @throws IOException              if writing fails
     */
    private void saveCache(Path path, String[] header, int size) throws IOException {

        if (size < 0 || size > cacheCapacity) {
            throw new IllegalArgumentException("Cache size must be between 0 and M");
        }

        try (FileWriter writer = new FileWriter(path.toFile(), StandardCharsets.UTF_8)) {
            writeCsvLine(writer, header);

            for (int i = 0; i < size; i++) {
                if (cache[i] != null) {
                    writeCsvLine(writer, cache[i]);
                }
            }
        }
    }

    // --------------- Fragment Merging ---------------

    /**
     * Merges consecutive sorted fragments from one level into the next level.
     * The last cache slot is reserved for output, leaving
     * {@code cacheCapacity - 1} input slots.
     * Open readers are closed and the cache is cleared after the merge attempt.
     *
     * @param level         input fragment level
     * @param startIndex    index of the first input fragment
     * @param fragmentCount number of input fragments
     * @param outputIndex   index of the resulting fragment
     * @throws IllegalArgumentException if {@code fragmentCount} exceeds
     *                                  {@code cacheCapacity - 1}
     * @throws IOException              if reading or writing fails
     */
    private void mergeGroup(int level, int startIndex,
            int fragmentCount, int outputIndex) throws IOException {

        if (fragmentCount <= 0)
            return;

        if (fragmentCount > cacheCapacity - 1)
            throw new IllegalArgumentException("Fragment count must not exceed M-1");

        BufferedReader[] readers = new BufferedReader[fragmentCount];

        try {
            openFragmentReaders(readers, level, startIndex);

            Path outputFragmentPath = getFragmentPath(level + 1, outputIndex);

            try (FileWriter writer = new FileWriter(outputFragmentPath.toFile(), StandardCharsets.UTF_8)) {
                writeCsvLine(writer, header);
                loadFirstTuples(readers);
                mergeTuples(readers, writer);
            }
        } finally {
            closeReaders(readers);
            Arrays.fill(cache, null);
        }
    }

    // ------- Helper Methods -------

    /**
     * Opens consecutive input fragments in UTF-8 and stores their readers
     * in the supplied array. The caller must close all successfully opened
     * readers, including when a later fragment fails to open.
     *
     * @param readers array to populate with input readers
     * @param level input fragment level
     * @param startIndex index of the first input fragment
     * @throws IOException if a fragment cannot be opened
     */
    private void openFragmentReaders(
            BufferedReader[] readers, int level, int startIndex)
            throws IOException {

        for (int j = 0; j < readers.length; j++) {
            Path inputFragmentPath = getFragmentPath(level, startIndex + j);

            readers[j] = new BufferedReader(
                    new InputStreamReader(
                            new FileInputStream(inputFragmentPath.toFile()),
                            StandardCharsets.UTF_8));
        }
    }

    /**
     * Skips each fragment header and loads its first data row into the
     * corresponding cache slot. Empty fragments are represented by null.
     *
     * @param readers input readers positioned at their fragment headers
     * @throws IOException if a fragment cannot be read
     */
    private void loadFirstTuples(BufferedReader[] readers) throws IOException {
        for (int j = 0; j < readers.length; j++) {
            readers[j].readLine(); // Each fragment repeats the header.

            String line = readers[j].readLine();
            cache[j] = (line == null) ? null : parseCsvLine(line);
        }
    }

    /**
     * Merges sorted input tuples by repeatedly writing the smallest
     * available tuple and advancing its source reader.
     *
     * @param readers input readers positioned after the cached tuples
     * @param writer  output writer with the header already written
     * @throws IOException if reading or writing fails
     */
    private void mergeTuples(BufferedReader[] readers, FileWriter writer)
            throws IOException {

        while (true) {
            int minIndex = findMinIndex(readers.length);

            if (minIndex == NOT_FOUND)
                break;

            // Reserve the final cache slot for the output tuple.
            cache[cacheCapacity - 1] = cache[minIndex];

            writeCsvLine(writer, cache[cacheCapacity - 1]);

            // Only the source of the emitted tuple needs a new row.
            String line = readers[minIndex].readLine();
            cache[minIndex] = (line == null) ? null : parseCsvLine(line);
        }
    }

    /**
     * Finds the smallest non-null tuple among the active input slots.
     * On equal keys, keeps the earlier fragment to preserve merge stability.
     *
     * @param fragmentCount number of active input slots to inspect
     * @return index of the minimum tuple, or -1 if all inputs are exhausted
     */
    private int findMinIndex(int fragmentCount) {
        int minIndex = NOT_FOUND;

        for (int j = 0; j < fragmentCount; j++) {
            if (cache[j] == null)
                continue;

            if (minIndex == NOT_FOUND
                    || comparator.compare(cache[j], cache[minIndex]) < 0) {
                minIndex = j;
            }
        }

        return minIndex;
    }

    /**
     * Closes all successfully opened readers, including after a partial
     * failure. Individual close failures do not prevent further cleanup.
     *
     * @param readers array of readers, possibly containing null entries
     */
    private void closeReaders(BufferedReader[] readers) {
        for (BufferedReader reader : readers) {
            if (reader == null)
                continue;

            try {
                reader.close();
            } catch (IOException ignore) {
                // Continue closing the remaining readers.
            }
        }
    }

    // --------------- CSV Utilities ---------------

    /**
     * Splits a semicolon-separated line, preserves empty fields and trims values.
     * Quoted fields containing semicolons are not supported.
     *
     * @param line CSV data row
     * @return field values in their original order
     */
    public static String[] parseCsvLine(String line) {
        String[] values = line.split(CSV_SEPARATOR, KEEP_TRAILING_EMPTY_FIELDS);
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
                lineBuilder.append(CSV_SEPARATOR);
            }
            String value = (values[i] == null) ? "" : values[i];
            lineBuilder.append(value);
        }
        lineBuilder.append('\n');

        writer.append(lineBuilder);
    }

    // --------------- File and Directory Management ---------------

    /**
     * Creates a unique run directory under the shared fragments directory
     * to prevent collisions between sorter instances.
     *
     * @return path to the newly created run directory
     * @throws RuntimeException if directory creation fails
     */
    private static Path createRunDir() {
        try {
            Files.createDirectories(FRAGMENTS_DIRECTORY);

            return Files.createTempDirectory(
                    FRAGMENTS_DIRECTORY, RUN_DIRECTORY_PREFIX);

        } catch (IOException e) {
            throw new RuntimeException(
                    "Unable to create run directory: "
                            + FRAGMENTS_DIRECTORY,
                    e);
        }
    }

    private void ensureOutputDir() {
        try {
            Files.createDirectories(outputDir);
        } catch (IOException e) {
            throw new RuntimeException("Unable to create output directory", e);
        }
    }

    private Path getFragmentPath(int level, int fragmentNumber) {
        return runDir.resolve(
                String.format(FRAGMENT_FILE_PATTERN, level, fragmentNumber));
    }

    /**
     * Attempts to delete each fragment from a completed merge level up to
     * {@code MAX_DELETE_ATTEMPTS} times.
     * Retries after a short pause and logs a warning if a fragment remains.
     * Interrupted retry sleeps are ignored by the current implementation.
     *
     * @param level         merge level to clean up
     * @param fragmentCount number of fragments in that level
     */
    private void deleteLevelFragments(int level, int fragmentCount) {
        for (int i = 0; i < fragmentCount; i++) {
            File temporaryFragment = getFragmentPath(level, i).toFile();
            boolean deleted = false;
            for (int attempt = 0; attempt < MAX_DELETE_ATTEMPTS && temporaryFragment.exists(); attempt++) {
                deleted = temporaryFragment.delete();
                if (deleted)
                    break;
                // Request GC and pause before retrying to mitigate transient file locks.
                System.gc();
                try {
                    Thread.sleep(DELETE_RETRY_DELAY_MS);
                } catch (InterruptedException ignore) {
                }
            }
            if (!deleted && temporaryFragment.exists()) {
                Terminal.warning("[WARN] Unable to delete fragment: " + temporaryFragment.getAbsolutePath()
                        + " (exists=" + temporaryFragment.exists()
                        + ", canWrite=" + temporaryFragment.canWrite() + ")");
            }
        }
    }

    // --------------- Object Representation ---------------

    public String toString() {
        return Arrays.toString(this.cache);
    }

}
