import java.time.LocalDate;

/**
 * Expense
 * Money the student spends. Reduces the balance.
 * Essential = rent, bills, fees, transport to class.
 * Optional  = eating out, shopping, entertainment (discretionary spending).
 * Author: Hafsa Zahid
 */
public class Expense extends Transaction {

    public static final String DEFAULT_CATEGORY = "Other";

    private final String category;
    private final boolean essential;

    /**
     * @param category  spending category; blank becomes "Other"
     * @param essential true for essential spending, false for optional
     */
    public Expense(String id, LocalDate date, double amount, String description, String origin,
                   String category, boolean essential) throws InvalidTransactionException {
        super(id, date, amount, description, origin);
        this.category = clean(category, DEFAULT_CATEGORY);
        this.essential = essential;
    }

    /** Expenses reduce the balance. */
    @Override
    public double getBalanceImpact() {
        return -getAmount();
    }

    @Override
    public String getType() {
        return "EXPENSE";
    }

    /** Saved after the common fields as: |category|essential */
    @Override
    protected String extraFileFields() {
        return "|" + category + "|" + essential;
    }

    @Override
    public String getLabel() {
        return category + (essential ? " (essential)" : " (optional)");
    }

    public String getCategory()  { return category; }
    public boolean isEssential() { return essential; }

    /** True if this expense is in the given category (case-insensitive). */
    public boolean isInCategory(String name) {
        return name != null && category.equalsIgnoreCase(name.trim());
    }

    /** True if the keyword appears in the category or description (case-insensitive). */
    public boolean matchesKeyword(String keyword) {
        if (keyword == null) return false;
        String k = keyword.trim().toLowerCase();
        return category.toLowerCase().contains(k) || getDescription().toLowerCase().contains(k);
    }
}
