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
    public final int[] indices;

    /** type à utiliser pour chaque colonne (même longueur que indices) */
    public final Type[] types;

    // -------------- Constructors -----------------

    /**
     * Constructeur AUTO : déduit NUM/TXT à la volée pour chaque comparaison.
     * (Garde une compatibilité avec l’ancienne version.)
     */
    public Comparateur(int[] indices) {
        this(indices, typesAuto(indices.length));
    }

    /**
     * Constructeur typé : force NUM ou TXT (ou AUTO) par colonne.
     * 
     * @param indices colonnes (ordre de priorité)
     * @param types   types correspondants (même longueur que indices)
     */
    public Comparateur(int[] indices, Type[] types) {
        if (indices == null || types == null || indices.length != types.length) {
            throw new IllegalArgumentException("indices et types doivent avoir la même longueur");
        }
        this.indices = indices;
        this.types = types.clone();
    }

    // -------------- Comparison Logic -----------------

    @Override
    public int compare(String[] nuplet1, String[] nuplet2) {
        for (int position = 0; position < indices.length; position++) {
            int indiceColonne = indices[position];
            Type type = types[position];

            String valeur1 = normaliser(nuplet1[indiceColonne]);
            String valeur2 = normaliser(nuplet2[indiceColonne]);

            int resultat = comparerValeurs(valeur1, valeur2, type);

            if (resultat != 0)
                return resultat;
        }
        return 0;
    }

    // -------------- Comparison Helpers -----------------

    private static int comparerValeurs(String valeur1, String valeur2, Type type) {
        if (valeur1.isEmpty() && valeur2.isEmpty())
            return 0;
        if (valeur1.isEmpty())
            return -1;
        if (valeur2.isEmpty())
            return 1;

        return switch (type) {
            case TXT -> valeur1.compareTo(valeur2);
            case NUM, AUTO -> compareNumeriqueOuLex(valeur1, valeur2);
        };
    }

    /** Compare numériquement (long). Suppose a et b numériques. */
    private static int compareNumerique(String valeur1, String valeur2) {
        long nombre1 = Long.parseLong(valeur1);
        long nombre2 = Long.parseLong(valeur2);
        return Long.compare(nombre1, nombre2);
    }

    /** Si les deux valeurs sont numériques => numérique, sinon lexicographique. */
    private static int compareNumeriqueOuLex(String valeur1, String valeur2) {
        if (estNumerique(valeur1) && estNumerique(valeur2))
            return compareNumerique(valeur1, valeur2);
        return valeur1.compareTo(valeur2); // fallback
    }

    // -------------- Value Normalization -----------------

    private static String normaliser(String valeur) {
        return valeur == null ? "" : valeur.trim();
    }

    // -------------- Numeric Validation -----------------

    /**
     * Retourne vrai si la chaîne ne contient que des chiffres 0-9 (pas de signe,
     * pas d’espace).
     */
    private static boolean estNumerique(String valeur) {
        for (int i = 0; i < valeur.length(); i++) {
            char caractere = valeur.charAt(i);
            if (caractere < '0' || caractere > '9')
                return false;
        }
        return true;
    }

    // -------------- Constructor Helpers -----------------

    private static Type[] typesAuto(int taille) {
        Type[] types = new Type[taille];
        for (int i = 0; i < taille; i++)
            types[i] = Type.AUTO;
        return types;
    }

}