import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * Abstract parent of every money movement. Income and Expense extend it and override
 * getBalanceImpact() and getType(), so FinanceManager can process a plain Transaction[]
 * array polymorphically without checking which subclass each element is.
 *
 * File format (one line per transaction, '|' separated):
 *   INCOME |id|date|amount|source|description|origin
 *   EXPENSE|id|date|amount|source|description|origin|category|essential
 * The first field stores the subclass, so reloading recreates the correct object.
 */
public abstract class Transaction {
    public static final double MAX_AMOUNT = 1_000_000_000.0;
    /** Where a transaction came from: typed in the console/API, or synced from the website's expense list. */
    public static final String FROM_APP = "APP";
    public static final String FROM_WEBSITE = "WEB";

    private final String id;
    private final LocalDate date;
    private final double amount;
    private final String description;
    private final String origin;

    protected Transaction(String id, LocalDate date, double amount, String description, String origin)
            throws InvalidTransactionException {
        if (id == null || !id.matches("T\\d{1,9}")) {
            throw new InvalidTransactionException("Invalid transaction ID: " + id);
        }
        if (date == null) {
            throw new InvalidTransactionException("Transaction date is required.");
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new InvalidTransactionException("Amount must be a positive number.");
        }
        if (amount > MAX_AMOUNT) {
            throw new InvalidTransactionException("Amount is too large.");
        }
        this.id = id;
        this.date = date;
        this.amount = Math.round(amount * 100) / 100.0;   // keep 2 decimal places (sen)
        this.description = clean(description, "");
        this.origin = FROM_WEBSITE.equals(origin) ? FROM_WEBSITE : FROM_APP;
    }

    // ---- polymorphic methods: each subclass gives its own answer ----

    /** + for money coming in, - for money going out. */
    public abstract double getBalanceImpact();

    /** "INCOME" or "EXPENSE" - also the first field of the file line. */
    public abstract String getType();

    /** Subclass-specific fields appended to the file line (may be empty). */
    protected abstract String extraFileFields();

    /** Short label for lists, e.g. "Food (optional)" or "Allowance". */
    public abstract String getLabel();

    // ---- shared behaviour ----

    public String getId()          { return id; }
    public LocalDate getDate()     { return date; }
    public double getAmount()      { return amount; }
    public String getDescription() { return description; }
    public String getOrigin()      { return origin; }

    public String toFileLine() {
        return getType() + "|" + id + "|" + date + "|" + amount + "|" + description + "|" + origin
                + extraFileFields();
    }

    /**
     * Rebuilds the right subclass from a line written by toFileLine().
     * This is how the transaction type, ID and date survive a restart.
     */
    public static Transaction fromFileLine(String line) throws InvalidTransactionException {
        if (line == null || line.trim().isEmpty()) {
            throw new InvalidTransactionException("Empty transaction line.");
        }
        String[] p = line.trim().split("\\|", -1);
        try {
            String type = p[0];
            String id = p[1];
            LocalDate date = LocalDate.parse(p[2]);
            double amount = Double.parseDouble(p[3]);
            String description = p[4];
            String origin = p[5];
            if (type.equals("INCOME") && p.length == 6) {
                return new Income(id, date, amount, description, origin);
            } else if (type.equals("EXPENSE") && p.length == 8) {
                return new Expense(id, date, amount, description, origin, p[6], Boolean.parseBoolean(p[7]));
            }
            throw new InvalidTransactionException("Unknown transaction type or wrong field count: " + line);
        } catch (ArrayIndexOutOfBoundsException | NumberFormatException | DateTimeException e) {
            throw new InvalidTransactionException("Corrupt transaction line: " + line);
        }
    }

    /** Removes the file separator and new lines from user text. */
    static String clean(String text, String fallback) {
        if (text == null) return fallback;
        String t = text.replace('|', '-').replace('\n', ' ').replace('\r', ' ').trim();
        if (t.length() > 100) t = t.substring(0, 100);
        return t.isEmpty() ? fallback : t;
    }

    @Override
    public String toString() {
        return String.format("%-6s %s %-7s %-28s %+10.2f", id, date, getType(),
                getLabel() + (description.isEmpty() ? "" : " - " + description), getBalanceImpact());
    }
}
