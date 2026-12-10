/**
 * Income
 * One income record (allowance, part-time pay, scholarship, etc.).
 * Note: e-wallet inflows are NOT automatically treated as income.
 * Owner: Hafsa Zahid
 */
public class Income {

    private int id;
    private String source;   // e.g. "Allowance", "Part-time", "Scholarship"
    private double amount;
    private String date;     // format YYYY-MM-DD

    public Income(int id, String source, double amount, String date) {
        this.id = id;
        this.source = source;
        this.amount = amount;
        this.date = date;
    }

    public int getId() { return id; }
    public String getSource() { return source; }
    public double getAmount() { return amount; }
    public String getDate() { return date; }

    public void setSource(String source) { this.source = source; }
    public void setAmount(double amount) { this.amount = amount; }
    public void setDate(String date) { this.date = date; }

    /** Format for income.txt: id|source|amount|date */
    public String toFileString() {
        return id + "|" + source + "|" + amount + "|" + date;
    }

    /** Rebuilds an Income from a saved line. Returns null if invalid. */
    public static Income fromFileString(String line) {
        if (line == null) return null;
        String[] p = line.split("\\|");
        if (p.length != 4) return null;
        try {
            return new Income(Integer.parseInt(p[0]), p[1], Double.parseDouble(p[2]), p[3]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toString() {
        return "[" + id + "] " + date + "  " + source + "  RM " + String.format("%.2f", amount);
    }
}
