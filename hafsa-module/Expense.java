/**
 * Expense
 * One expense record. Essential expenses (rent, food, transport) are
 * tracked separately from discretionary spending.
 * Owner: Hafsa Zahid
 */
public class Expense {

    // Allowed categories (plain array, no collections)
    public static final String[] CATEGORIES = {
        "Food", "Transport", "Rent", "Utilities", "Education",
        "Shopping", "Entertainment", "Health", "Other"
    };

    private int id;
    private String description;
    private String category;
    private double amount;
    private String date;        // format YYYY-MM-DD
    private boolean essential;  // true = essential, false = discretionary

    public Expense(int id, String description, String category, double amount,
                   String date, boolean essential) {
        this.id = id;
        this.description = description;
        this.category = category;
        this.amount = amount;
        this.date = date;
        this.essential = essential;
    }

    public int getId() { return id; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public double getAmount() { return amount; }
    public String getDate() { return date; }
    public boolean isEssential() { return essential; }

    public void setDescription(String d) { this.description = d; }
    public void setCategory(String c) { this.category = c; }
    public void setAmount(double a) { this.amount = a; }
    public void setDate(String d) { this.date = d; }
    public void setEssential(boolean e) { this.essential = e; }

    /** Format for expenses.txt: id|description|category|amount|date|essential */
    public String toFileString() {
        return id + "|" + description + "|" + category + "|" + amount + "|" + date + "|" + essential;
    }

    /** Rebuilds an Expense from a saved line. Returns null if invalid. */
    public static Expense fromFileString(String line) {
        if (line == null) return null;
        String[] p = line.split("\\|");
        if (p.length != 6) return null;
        try {
            return new Expense(Integer.parseInt(p[0]), p[1], p[2],
                    Double.parseDouble(p[3]), p[4], Boolean.parseBoolean(p[5]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toString() {
        return "[" + id + "] " + date + "  " + description + " (" + category + ", "
                + (essential ? "essential" : "discretionary") + ")  RM "
                + String.format("%.2f", amount);
    }
}
