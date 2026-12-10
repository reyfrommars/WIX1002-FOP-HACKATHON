/**
 * ExpenseSearch
 * Read-only search, sort and breakdown tools over the expenses held by
 * FinanceManager. Uses plain arrays and loops only (no Java Collections).
 * It never changes the stored transactions, so it cannot corrupt saved data.
 * Author: Hafsa Zahid
 */
public class ExpenseSearch {

    /** Copies every Expense out of FinanceManager into an exact-size array. */
    public static Expense[] allExpenses(FinanceManager fm) {
        int n = 0;
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            if (fm.getTransaction(i) instanceof Expense) n++;
        }
        Expense[] result = new Expense[n];
        int j = 0;
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            Transaction t = fm.getTransaction(i);
            if (t instanceof Expense) result[j++] = (Expense) t;
        }
        return result;
    }

    /** Linear search: expenses whose category matches (case-insensitive). */
    public static Expense[] searchByCategory(FinanceManager fm, String category) {
        Expense[] all = allExpenses(fm);
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i].getCategory().equalsIgnoreCase(category.trim())) n++;
        }
        Expense[] result = new Expense[n];
        int j = 0;
        for (int i = 0; i < all.length; i++) {
            if (all[i].getCategory().equalsIgnoreCase(category.trim())) result[j++] = all[i];
        }
        return result;
    }

    /** Linear search: expenses whose description or category contains the keyword. */
    public static Expense[] searchByKeyword(FinanceManager fm, String keyword) {
        String k = keyword.trim().toLowerCase();
        Expense[] all = allExpenses(fm);
        int n = 0;
        for (int i = 0; i < all.length; i++) {
            if (matches(all[i], k)) n++;
        }
        Expense[] result = new Expense[n];
        int j = 0;
        for (int i = 0; i < all.length; i++) {
            if (matches(all[i], k)) result[j++] = all[i];
        }
        return result;
    }

    /** Returns the largest expenses first (bubble sort on a copy), at most 'limit' items. */
    public static Expense[] topExpenses(FinanceManager fm, int limit) {
        Expense[] arr = allExpenses(fm);
        for (int i = 0; i < arr.length - 1; i++) {
            for (int j = 0; j < arr.length - 1 - i; j++) {
                if (arr[j].getAmount() < arr[j + 1].getAmount()) {
                    Expense tmp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = tmp;
                }
            }
        }
        int size = arr.length < limit ? arr.length : limit;
        Expense[] top = new Expense[size];
        for (int i = 0; i < size; i++) top[i] = arr[i];
        return top;
    }

    /** Sum of essential expenses (index 0) and optional expenses (index 1). */
    public static double[] essentialVsOptional(FinanceManager fm) {
        double[] totals = new double[2];
        Expense[] all = allExpenses(fm);
        for (int i = 0; i < all.length; i++) {
            if (all[i].isEssential()) totals[0] += all[i].getAmount();
            else totals[1] += all[i].getAmount();
        }
        return totals;
    }

    /** Adds up a list of expenses. */
    public static double total(Expense[] list) {
        double sum = 0;
        for (int i = 0; i < list.length; i++) sum += list[i].getAmount();
        return sum;
    }

    private static boolean matches(Expense e, String k) {
        return e.getDescription().toLowerCase().contains(k)
                || e.getCategory().toLowerCase().contains(k);
    }
}
