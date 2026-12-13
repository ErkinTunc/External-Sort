package external_sort;

import java.math.BigInteger;
import java.util.Arrays;
import java.util.Comparator;

/**
 * Compares tuples using selected columns in priority order.
 * Empty and null values are ordered before non-empty values.
 * NUM and AUTO use numeric comparison when both values contain only digits;
 * otherwise, they use lexicographic comparison.
 *
 * @author Erkin Tunc BOYA
 * @since 2025-10-01
 */
class Comparateur implements Comparator<String[]> {

    // ----- Comparison Types -----

    public enum Type {
        NUM, TXT, AUTO
    }

    // ----- Fields -----

    private final int[] columnIndices;
    private final Type[] comparisonTypes;

    // ----- Constructors -----

    public Comparateur(int[] columnIndices) {
        this(columnIndices, createDefaultTypes(columnIndices.length));
    }

    /**
     * Configures a comparison mode for each selected column.
     *
     * @param columnIndices   column indices in priority order
     * @param comparisonTypes corresponding comparison modes
     * @throws IllegalArgumentException if either array is null
     *                                  or their lengths differ
     */
    public Comparateur(int[] columnIndices, Type[] comparisonTypes) {
        if (columnIndices == null || comparisonTypes == null
                || columnIndices.length != comparisonTypes.length) {
            throw new IllegalArgumentException(
                    "indices et types doivent avoir la même longueur");
        }

        this.columnIndices = columnIndices.clone();
        this.comparisonTypes = comparisonTypes.clone();
    }

    // --- Helper Methods ---

    private static Type[] createDefaultTypes(int size) {
        Type[] comparisonTypes = new Type[size];
        Arrays.fill(comparisonTypes, Type.AUTO);
        return comparisonTypes;
    }

    // ----- Accessors -----

    int[] getColumnIndices() {
        return columnIndices.clone();
    }

    Type[] getComparisonTypes() {
        return comparisonTypes.clone();
    }

    // ----- Comparison Logic -----

    /**
     * Compares tuples using the first selected column with unequal values.
     * Subsequent columns are considered only when previous values are equal.
     *
     * @param tuple1 first tuple
     * @param tuple2 second tuple
     * @return negative if tuple1 precedes tuple2, positive if it follows,
     *         or zero if all selected values compare equally
     */
    @Override
    public int compare(String[] tuple1, String[] tuple2) {
        for (int position = 0; position < columnIndices.length; position++) {
            int columnIndex = columnIndices[position];
            Type type = comparisonTypes[position];

            String value1 = normalize(tuple1[columnIndex]);
            String value2 = normalize(tuple2[columnIndex]);

            int result = compareValues(value1, value2, type);

            if (result != 0)
                return result;
        }

        return 0;
    }

    // --- Helper Methods ---

    /**
     * Compares normalized values according to the selected comparison mode.
     * Empty values take precedence over non-empty values.
     *
     * @param value1 first normalized value
     * @param value2 second normalized value
     * @param type   comparison mode
     * @return comparison result
     */
    private static int compareValues(String value1, String value2, Type type) {
        if (value1.isEmpty() && value2.isEmpty())
            return 0;
        if (value1.isEmpty())
            return -1;
        if (value2.isEmpty())
            return 1;

        return switch (type) {
            case TXT -> value1.compareTo(value2);
            case NUM, AUTO -> compareNumericOrLexical(value1, value2);
        };
    }

    private static int compareNumeric(String value1, String value2) {
        BigInteger number1 = new BigInteger(value1);
        BigInteger number2 = new BigInteger(value2);

        return number1.compareTo(number2);
    }

    /**
     * Orders numeric values before text values to ensure transitive ordering.
     * Values of the same category are compared numerically or lexicographically.
     *
     * @param value1 first non-empty normalized value
     * @param value2 second non-empty normalized value
     * @return comparison result
     */
    private static int compareNumericOrLexical(String value1, String value2) {
        boolean firstIsNumeric = isNumeric(value1);
        boolean secondIsNumeric = isNumeric(value2);

        if (firstIsNumeric && secondIsNumeric)
            return compareNumeric(value1, value2);

        if (firstIsNumeric)
            return -1;

        if (secondIsNumeric)
            return 1;

        return value1.compareTo(value2);
    }

    // ----- Value Normalization -----

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    // ----- Numeric Validation -----

    /**
     * Checks whether a value contains only ASCII digits.
     * Empty strings must be handled before calling this method.
     *
     * @param value value to inspect
     * @return false if any character is outside the range 0-9
     */
    private static boolean isNumeric(String value) {
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);

            if (character < '0' || character > '9')
                return false;
        }

        return true;
    }
}