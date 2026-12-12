/**
 * Comparateur.java 
 * 
 * Comparateur de n-uplets (tableaux de chaînes) selon une liste d'indices de colonnes.
 * 
 * @author Erkin Tunc BOYA
 * @version 1.5
 * @since   2025-10-01
 */

package external_sort;

import java.util.Arrays;
import java.util.Comparator;

/**
 * Le comparateur définit un ordre sur des n-uplets en fonction d’une
 * sous-liste de leurs colonnes.
 *
 * Règles :
 * - Si les deux valeurs sont numériques (suite de chiffres), comparaison
 * numérique (long).
 * - Sinon, comparaison lexicographique (String.compareTo).
 * - Valeur vide/null considérée plus petite.
 */
class Comparateur implements Comparator<String[]> {

    // -------------- Comparison Types -----------------

    /** Type de comparaison pour chaque colonne. */
    public enum Type {
        NUM, TXT, AUTO
    }

    // -------------- Fields -----------------

    /** indices des colonnes à comparer, dans l’ordre de priorité */
    public final int[] columnIndices;

    /** type à utiliser pour chaque colonne (même longueur que columnIndices) */
    public final Type[] comparisonTypes;

    // -------------- Constructors -----------------

    /**
     * Constructeur AUTO : déduit NUM/TXT à la volée pour chaque comparaison.
     * (Garde une compatibilité avec l’ancienne version.)
     */
    public Comparateur(int[] columnIndices) {
        this(columnIndices, createDefaultTypes(columnIndices.length));
    }

    /**
     * Constructeur typé : force NUM ou TXT (ou AUTO) par colonne.
     * 
     * @param columnIndices colonnes (ordre de priorité)
     * @param comparisonTypes types correspondants (même longueur que columnIndices)
     */
    public Comparateur(int[] columnIndices, Type[] comparisonTypes) {
        if (columnIndices == null || comparisonTypes == null || columnIndices.length != comparisonTypes.length) {
            throw new IllegalArgumentException("indices et types doivent avoir la même longueur");
        }
        this.columnIndices = columnIndices;
        this.comparisonTypes = comparisonTypes.clone();
    }

    // -------------- Comparison Logic -----------------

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

    // -------------- Comparison Helpers -----------------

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

    /** Compare numériquement (long). Suppose value1 et value2 numériques. */
    private static int compareNumeric(String value1, String value2) {
        long number1 = Long.parseLong(value1);
        long number2 = Long.parseLong(value2);
        return Long.compare(number1, number2);
    }

    /** Si les deux valeurs sont numériques => numérique, sinon lexicographique. */
    private static int compareNumericOrLexical(String value1, String value2) {
        if (isNumeric(value1) && isNumeric(value2))
            return compareNumeric(value1, value2);
        return value1.compareTo(value2); // fallback
    }

    // -------------- Value Normalization -----------------

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    // -------------- Numeric Validation -----------------

    /**
     * Retourne vrai si la chaîne ne contient que des chiffres 0-9 (pas de signe,
     * pas d’espace).
     */
    private static boolean isNumeric(String value) {
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character < '0' || character > '9')
                return false;
        }
        return true;
    }

    // -------------- Constructor Helpers -----------------

    private static Type[] createDefaultTypes(int size) {
        Type[] comparisonTypes = new Type[size];
        Arrays.fill(comparisonTypes, Type.AUTO);
        return comparisonTypes;
    }

}