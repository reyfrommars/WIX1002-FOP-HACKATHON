import java.time.LocalDate;

/** Money spent. Decreases the balance. Essential = rent, bills; optional = food out, shopping. */
public class Expense extends Transaction {
    private final String category;
    private final boolean essential;

    public Expense(String id, LocalDate date, double amount, String description, String origin,
                   String category, boolean essential) throws InvalidTransactionException {
        super(id, date, amount, description, origin);
        this.category = clean(category, "Other");
        this.essential = essential;
    }

    @Override
    public double getBalanceImpact() {
        return -getAmount();              // money out
    }

    @Override
    public String getType() {
        return "EXPENSE";
    }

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
}
