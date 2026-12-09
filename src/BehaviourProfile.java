/**
 * Abstract base class for a student's spending characteristics.
 * Stores typical OPTIONAL spending per month, split into early (day 1-10),
 * middle (11-20) and late (21-end) periods.
 *
 * Subclasses (EarlyMonthProfile, MidMonthProfile, LateMonthProfile,
 * ConsistentProfile) override getPatternName() and getAdvice() - this is
 * the inheritance + polymorphism used by the rest of the program.
 * Owner: Farihin
 */
public abstract class BehaviourProfile {
    // Codes used by the questionnaire ("when do you spend most?")
    public static final int EARLY = 0, MIDDLE = 1, LATE = 2, CONSISTENT = 3;

    private final double[] periodAmounts = new double[3];
    private int completedMonthsUsed = 0;
    private String topCategory = "Not enough data";

    protected BehaviourProfile(double early, double middle, double late) {
        periodAmounts[0] = Math.max(0, early);
        periodAmounts[1] = Math.max(0, middle);
        periodAmounts[2] = Math.max(0, late);
    }

    /** Factory: picks the right subclass. A period is "dominant" if it holds >= 45% of spending. */
    public static BehaviourProfile create(double early, double middle, double late) {
        double total = Math.max(0, early) + Math.max(0, middle) + Math.max(0, late);
        if (total > 0) {
            if (early / total >= 0.45)  return new EarlyMonthProfile(early, middle, late);
            if (middle / total >= 0.45) return new MidMonthProfile(early, middle, late);
            if (late / total >= 0.45)   return new LateMonthProfile(early, middle, late);
        }
        return new ConsistentProfile(early, middle, late);
    }

    // ---- polymorphic methods (each subclass overrides these) ----
    public abstract String getPatternName();
    public abstract String getAdvice();

    // ---- shared behaviour ----
    public double getPeriodAmount(int period) { return periodAmounts[period]; }

    public double getMonthlyOptionalSpending() {
        return periodAmounts[0] + periodAmounts[1] + periodAmounts[2];
    }

    public double getShare(int period) {
        double total = getMonthlyOptionalSpending();
        return total <= 0 ? 1.0 / 3 : periodAmounts[period] / total;
    }

    public int getCompletedMonthsUsed()       { return completedMonthsUsed; }
    public void setCompletedMonthsUsed(int m) { completedMonthsUsed = m; }
    public String getTopCategory()            { return topCategory; }
    public void setTopCategory(String c)      { topCategory = c; }

    /** How much we trust the prediction. 0 completed months = questionnaire only. */
    public String getConfidence() {
        if (completedMonthsUsed == 0) return "LOW";
        if (completedMonthsUsed < 3)  return "MEDIUM";
        return "HIGH";
    }

    @Override
    public String toString() {
        return String.format("%s: monthly optional RM%.2f (early %.0f / mid %.0f / late %.0f), months of data=%d, confidence=%s",
                getPatternName(), getMonthlyOptionalSpending(), periodAmounts[0], periodAmounts[1], periodAmounts[2],
                completedMonthsUsed, getConfidence());
    }
}
