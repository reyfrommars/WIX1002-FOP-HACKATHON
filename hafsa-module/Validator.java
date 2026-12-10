import java.util.Scanner;

/**
 * Validator
 * Shared input validation used by the console menu and the web server.
 * All checks return true/false so they can be reused anywhere.
 * Owner: Hafsa Zahid
 */
public class Validator {

    public static final double MAX_AMOUNT = 1000000.0; // sanity upper limit (RM)

    /** Nickname: 1-30 characters, not blank, no '|' (used as file separator). */
    public static boolean isValidNickname(String name) {
        if (name == null) return false;
        String t = name.trim();
        return t.length() >= 1 && t.length() <= 30 && t.indexOf('|') == -1;
    }

    /** Money amount that may be zero (e.g. part-time income). */
    public static boolean isValidNonNegativeAmount(double amount) {
        return amount >= 0 && amount <= MAX_AMOUNT && !Double.isNaN(amount);
    }

    /** Money amount that must be more than zero (e.g. an expense). */
    public static boolean isValidPositiveAmount(double amount) {
        return amount > 0 && amount <= MAX_AMOUNT && !Double.isNaN(amount);
    }

    /** Free-text description: not blank, max 50 chars, no '|'. */
    public static boolean isValidText(String text) {
        if (text == null) return false;
        String t = text.trim();
        return t.length() >= 1 && t.length() <= 50 && t.indexOf('|') == -1;
    }

    /** Category must be one of Expense.CATEGORIES (case-insensitive). */
    public static boolean isValidCategory(String category) {
        if (category == null) return false;
        for (int i = 0; i < Expense.CATEGORIES.length; i++) {
            if (Expense.CATEGORIES[i].equalsIgnoreCase(category.trim())) return true;
        }
        return false;
    }

    /** Date in YYYY-MM-DD with a valid month and day (leap years handled). */
    public static boolean isValidDate(String date) {
        if (date == null || date.length() != 10) return false;
        if (date.charAt(4) != '-' || date.charAt(7) != '-') return false;
        try {
            int y = Integer.parseInt(date.substring(0, 4));
            int m = Integer.parseInt(date.substring(5, 7));
            int d = Integer.parseInt(date.substring(8, 10));
            if (y < 2000 || y > 2100 || m < 1 || m > 12 || d < 1) return false;
            int[] daysInMonth = {31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
            boolean leap = (y % 4 == 0 && y % 100 != 0) || (y % 400 == 0);
            int max = daysInMonth[m - 1];
            if (m == 2 && leap) max = 29;
            return d <= max;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // ---------- Scanner helpers for the console menu ----------

    /** Keeps asking until the user types a valid number >= 0. */
    public static double readAmount(Scanner sc, String prompt, boolean allowZero) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                double v = Double.parseDouble(line);
                if (allowZero ? isValidNonNegativeAmount(v) : isValidPositiveAmount(v)) return v;
            } catch (NumberFormatException e) {
                // fall through to error message
            }
            System.out.println("  Invalid amount. Enter a number "
                    + (allowZero ? "of 0 or more." : "greater than 0."));
        }
    }

    /** Keeps asking until the user types valid text. */
    public static String readText(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            if (isValidText(line)) return line;
            System.out.println("  Invalid text. Use 1-50 characters and no '|'.");
        }
    }

    /** Keeps asking until the user types a valid date (blank = default). */
    public static String readDate(Scanner sc, String prompt, String defaultDate) {
        while (true) {
            System.out.print(prompt + " [" + defaultDate + "]: ");
            String line = sc.nextLine().trim();
            if (line.length() == 0) return defaultDate;
            if (isValidDate(line)) return line;
            System.out.println("  Invalid date. Use YYYY-MM-DD.");
        }
    }

    /** Keeps asking until the user types a whole number in [min, max]. */
    public static int readInt(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(line);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException e) {
                // fall through
            }
            System.out.println("  Please enter a number from " + min + " to " + max + ".");
        }
    }

    /** y/n question. */
    public static boolean readYesNo(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String line = sc.nextLine().trim().toLowerCase();
            if (line.equals("y") || line.equals("yes")) return true;
            if (line.equals("n") || line.equals("no")) return false;
            System.out.println("  Please type y or n.");
        }
    }
}
