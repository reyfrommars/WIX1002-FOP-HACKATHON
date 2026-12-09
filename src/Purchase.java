/**
 * Represents a proposed purchase that the student wants to assess.
 * Owner: Farihin
 */
public class Purchase {
    private final String name;
    private final double amount;   // in RM
    private final String category;

    public Purchase(String name, double amount, String category) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Purchase amount must be a positive number.");
        }
        this.name = (name == null || name.trim().isEmpty()) ? "Checkout purchase" : name.trim();
        this.amount = amount;
        this.category = (category == null || category.trim().isEmpty()) ? "General" : category.trim();
    }

    /** Convenience constructor for the checkout flow, where only the amount is known. */
    public Purchase(double amount) {
        this("Checkout purchase", amount, "General");
    }

    public String getName()     { return name; }
    public double getAmount()   { return amount; }
    public String getCategory() { return category; }

    @Override
    public String toString() {
        return String.format("%s (%s): RM%.2f", name, category, amount);
    }
}
