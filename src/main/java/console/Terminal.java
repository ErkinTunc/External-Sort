package console;

/**
 * Prints colored console messages using ANSI escape sequences.
 * Set the NO_COLOR environment variable to disable colors.
 */
public final class Terminal {

    // --------------- Constants ---------------

    private static final String RESET = "\u001B[0m";
    private static final String CYAN = "\u001B[1;36m";
    private static final String GREEN = "\u001B[1;32m";
    private static final String YELLOW = "\u001B[33m";

    private static final boolean COLOR_ENABLED = System.getenv("NO_COLOR") == null;

    // --------------- Constructor ---------------

    private Terminal() {
    }

    // --------------- Console Output ---------------

    public static void info(String message) {
        print(CYAN, message);
    }

    public static void success(String message) {
        print(GREEN, message);
    }

    public static void warning(String message) {
        print(YELLOW, message);
    }

    // ------- Helper Methods -------

    private static void print(String color, String message) {
        System.out.println(COLOR_ENABLED ? color + message + RESET : message);
    }
}
