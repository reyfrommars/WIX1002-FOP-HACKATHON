import java.time.LocalDate;

/** Money received, e.g. allowance, PTPTN, part-time job. Increases the balance. */
public class Income extends Transaction {

    public Income(String id, LocalDate date, double amount, String source, String origin)
            throws InvalidTransactionException {
        super(id, date, amount, clean(source, "Income"), origin);
    }

    @Override
    public double getBalanceImpact() {
        return getAmount();               // money in
    }

    @Override
    public String getType() {
        return "INCOME";
    }

    @Override
    protected String extraFileFields() {
        return "";
    }

    @Override
    public String getLabel() {
        return "Income";
    }

    /** For income the description holds the source (Allowance, Salary...). */
    public String getSource() {
        return getDescription();
    }
}
