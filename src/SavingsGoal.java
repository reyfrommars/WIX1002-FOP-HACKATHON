/** One savings goal, e.g. "Laptop", target RM1500, already saved RM300. Saved money is protected. */
public class SavingsGoal {
    private final String name;
    private final double target;
    private double saved;

    public SavingsGoal(String name, double target, double saved) throws InvalidTransactionException {
        String n = Transaction.clean(name, "");
        if (n.isEmpty()) throw new InvalidTransactionException("Goal name is required.");
        if (!(target > 0) || target > Transaction.MAX_AMOUNT) throw new InvalidTransactionException("Goal target must be a positive amount.");
        if (!(saved >= 0) || saved > Transaction.MAX_AMOUNT) throw new InvalidTransactionException("Saved amount cannot be negative.");
        this.name = n;
        this.target = target;
        this.saved = saved;
    }

    public String getName()   { return name; }
    public double getTarget() { return target; }
    public double getSaved()  { return saved; }

    public double getProgressPercent() {
        return Math.min(100.0, saved / target * 100.0);
    }

    public double getRemaining() {
        return Math.max(0, target - saved);
    }

    void addToSaved(double amount) {
        saved += amount;
    }

    /** File format: name|target|saved (same as the website's goal= line). */
    public String toFileLine() {
        return name + "|" + target + "|" + saved;
    }

    public static SavingsGoal fromFileLine(String line) throws InvalidTransactionException {
        String[] p = line.trim().split("\\|", -1);
        if (p.length != 3) throw new InvalidTransactionException("Savings goal must be name|target|saved.");
        try {
            return new SavingsGoal(p[0], Double.parseDouble(p[1].trim()), Double.parseDouble(p[2].trim()));
        } catch (NumberFormatException e) {
            throw new InvalidTransactionException("Invalid number in savings goal: " + line);
        }
    }

    @Override
    public String toString() {
        return String.format("%-20s RM%10.2f / RM%10.2f  (%5.1f%%)", name, saved, target, getProgressPercent());
    }
}
