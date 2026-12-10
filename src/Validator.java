/**
 * Validator
 * Shared input validation for the console menu (and anything else that needs it).
 * Every check returns true/false so it can be reused without side effects.
 * Author: Hafsa Zahid
 */
public class Validator {

    public static final int MAX_NAME_LENGTH = 40;
    public static final int MAX_CATEGORY_LENGTH = 30;
    public static final int MAX_TEXT_LENGTH = 100;

    /** Name: 1-40 characters, letters, spaces, apostrophes, dots or hyphens only. */
    public static boolean isValidName(String name) {
        if (name == null) return false;
        String t = name.trim();
        if (t.length() < 1 || t.length() > MAX_NAME_LENGTH) return false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (!(Character.isLetter(c) || c == ' ' || c == '\'' || c == '.' || c == '-')) return false;
        }
        return true;
    }

    /** Category: 1-30 characters, letters, digits, spaces, '&' or '-' only. */
    public static boolean isValidCategory(String category) {
        if (category == null) return false;
        String t = category.trim();
        if (t.length() < 1 || t.length() > MAX_CATEGORY_LENGTH) return false;
        boolean hasLetter = false;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (Character.isLetter(c)) hasLetter = true;
            else if (!(Character.isDigit(c) || c == ' ' || c == '&' || c == '-')) return false;
        }
        return hasLetter;
    }

    /** Required text (e.g. income source): 1-100 characters and no '|' (the file separator). */
    public static boolean isValidRequiredText(String text) {
        if (text == null) return false;
        String t = text.trim();
        return t.length() >= 1 && t.length() <= MAX_TEXT_LENGTH && t.indexOf('|') == -1;
    }

    /** Optional text (e.g. description): may be blank, max 100 characters, no '|'. */
    public static boolean isValidOptionalText(String text) {
        if (text == null) return true;
        return text.trim().length() <= MAX_TEXT_LENGTH && text.indexOf('|') == -1;
    }

    /** Money amount: a real number above zero and within the app's limit. */
    public static boolean isValidAmount(double amount) {
        return !Double.isNaN(amount) && !Double.isInfinite(amount)
                && amount > 0 && amount <= Transaction.MAX_AMOUNT;
    }

    /** Accepts y / yes / n / no (any case). */
    public static boolean isYesNo(String answer) {
        if (answer == null) return false;
        String a = answer.trim().toLowerCase();
        return a.equals("y") || a.equals("yes") || a.equals("n") || a.equals("no");
    }

    /** Capitalises the first letter of each word: "food delivery" -> "Food Delivery". */
    public static String toTitleCase(String text) {
        String t = text.trim().toLowerCase();
        StringBuilder sb = new StringBuilder();
        boolean upperNext = true;
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            sb.append(upperNext ? Character.toUpperCase(c) : c);
            upperNext = (c == ' ' || c == '-');
        }
        return sb.toString();
    }
}
