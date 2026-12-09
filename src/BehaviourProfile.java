/**
 * Stores a student's spending characteristics: how much OPTIONAL money they
 * typically spend in a month, split into early (day 1-10), middle (11-20)
 * and late (21-end) periods.
 * Owner: Farihin
 */
public class BehaviourProfile {
    public static final int EARLY = 0, MIDDLE = 1, LATE = 2, CONSISTENT = 3;
    private static final String[] PATTERN_NAMES = {"EARLY_MONTH", "MID_MONTH", "LATE_MONTH", "CONSISTENT"};

    private final double[] periodAmounts = new double[3]; // typical optional spend per period (RM)
    private int completedMonthsUsed = 0;
    private String topCategory = "Not enough data";

    public BehaviourProfile(double early, double middle, double late) {
        periodAmounts[EARLY] = Math.max(0, early);
        periodAmounts[MIDDLE] = Math.max(0, middle);
        periodAmounts[LATE] = Math.max(0, late);
    }

    public double getPeriodAmount(int period) { return periodAmounts[period]; }

    public double getMonthlyOptionalSpending() {
        return periodAmounts[0] + periodAmounts[1] + periodAmounts[2];
    }

    public double getShare(int period) {
        double total = getMonthlyOptionalSpending();
        return total <= 0 ? 1.0 / 3 : periodAmounts[period] / total;
    }

    /** The dominant pattern, or CONSISTENT if no period clearly dominates (>= 45%). */
    public int getPattern() {
        int best = EARLY;
        for (int p = 1; p < 3; p++) if (periodAmounts[p] > periodAmounts[best]) best = p;
        return getShare(best) >= 0.45 ? best : CONSISTENT;
    }

    public String getPatternName() { return PATTERN_NAMES[getPattern()]; }

    public int getCompletedMonthsUsed()          { return completedMonthsUsed; }
    public void setCompletedMonthsUsed(int m)    { completedMonthsUsed = m; }
    public String getTopCategory()               { return topCategory; }
    public void setTopCategory(String c)         { topCategory = c; }

    /** How much we trust the prediction. 0 months = questionnaire only. */
    public String getConfidence() {
        if (completedMonthsUsed == 0) return "LOW";
        if (completedMonthsUsed < 3)  return "MEDIUM";
        return "HIGH";
    }

    @Override
    public String toString() {
        return String.format("Pattern=%s, monthly optional=RM%.2f (early %.0f / mid %.0f / late %.0f), months of data=%d, confidence=%s",
                getPatternName(), getMonthlyOptionalSpending(), periodAmounts[0], periodAmounts[1], periodAmounts[2],
                completedMonthsUsed, getConfidence());
    }
}