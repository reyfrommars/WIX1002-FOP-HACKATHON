import java.time.LocalDate;

/**
 * Income
 * Money the student receives (allowance, PTPTN, part-time pay, scholarship).
 * Adds to the balance. E-wallet top-ups are NOT treated as income automatically.
 * Author: Hafsa Zahid
 */
public class Income extends Transaction {

    public static final String DEFAULT_SOURCE = "Income";

    /**
     * @param id     transaction ID in the form T0001
     * @param date   date the money was received
     * @param amount amount in RM (must be positive; checked by Transaction)
     * @param source where the money came from; blank becomes "Income"
     * @param origin Transaction.FROM_APP or Transaction.FROM_WEBSITE
     */
    public Income(String id, LocalDate date, double amount, String source, String origin)
            throws InvalidTransactionException {
        super(id, date, amount, clean(source, DEFAULT_SOURCE), origin);
    }

    /** Income increases the balance. */
    @Override
    public double getBalanceImpact() {
        return getAmount();
    }

    @Override
    public String getType() {
        return "INCOME";
    }

    /** Income has no extra fields after the common ones in the saved file. */
    @Override
    protected String extraFileFields() {
        return "";
    }

    @Override
    public String getLabel() {
        return "Income";
    }

    /** For income, the description field stores the source. */
    public String getSource() {
        return getDescription();
    }
}
