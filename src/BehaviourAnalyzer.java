import java.time.LocalDate;

/**
 * Builds the initial profile from the questionnaire and updates it as real
 * dated records accumulate. Recent months count more (weights 3, 2, 1...).
 * Owner: Farihin
 */
public class BehaviourAnalyzer {
    private static final int FULL_CONFIDENCE_MONTHS = 3;

    /**
     * Initial profile from the questionnaire.
     * @param monthlyOptionalEstimate student's estimate of optional spending per month (RM)
     * @param heaviestPeriod BehaviourProfile.EARLY / MIDDLE / LATE / CONSISTENT
     */
    public BehaviourProfile createInitialProfile(double monthlyOptionalEstimate, int heaviestPeriod) {
        if (Double.isNaN(monthlyOptionalEstimate) || Double.isInfinite(monthlyOptionalEstimate)
                || monthlyOptionalEstimate < 0) {
            throw new IllegalArgumentException("Monthly spending estimate cannot be negative.");
        }
        double[] share;
        switch (heaviestPeriod) {
            case BehaviourProfile.EARLY:  share = new double[]{0.6, 0.2, 0.2}; break;
            case BehaviourProfile.MIDDLE: share = new double[]{0.2, 0.6, 0.2}; break;
            case BehaviourProfile.LATE:   share = new double[]{0.2, 0.2, 0.6}; break;
            default:                      share = new double[]{1 / 3.0, 1 / 3.0, 1 / 3.0};
        }
        return BehaviourProfile.create(monthlyOptionalEstimate * share[0],
                                       monthlyOptionalEstimate * share[1],
                                       monthlyOptionalEstimate * share[2]);
    }

    /**
     * Refines the profile using COMPLETED months of real records.
     * - The current (unfinished) month is ignored, so a partial month is never mistaken for low spending.
     * - Months with no records are NOT treated as zero spending; they are simply unknown.
     * - Essential expenses are excluded because Hafsa's unreserved funds already account for them.
     */
    public BehaviourProfile updateProfile(BehaviourProfile initial, SpendingHistory history, LocalDate today) {
        int currentIdx = today.getYear() * 12 + (today.getMonthValue() - 1);

        int[] months = history.getDistinctMonthIndexes();
        int completed = 0;
        double weightedMonths = 0;
        for (int i = 0; i < months.length; i++) {
            if (months[i] < currentIdx) {
                completed++;
                weightedMonths += weight(currentIdx - months[i]);
            }
        }

        // Insufficient data: keep the questionnaire numbers.
        if (completed == 0) {
            BehaviourProfile copy = BehaviourProfile.create(initial.getPeriodAmount(0),
                    initial.getPeriodAmount(1), initial.getPeriodAmount(2));
            copy.setCompletedMonthsUsed(0);
            copy.setTopCategory(history.getTopOptionalCategory());
            return copy;
        }

        double[] weightedSum = new double[3];
        for (int i = 0; i < history.getCount(); i++) {
            SpendingHistory.SpendingRecord r = history.getRecord(i);
            int idx = r.getMonthIndex();
            if (idx >= currentIdx || r.isEssential()) continue;
            weightedSum[r.getPeriod()] += r.getAmount() * weight(currentIdx - idx);
        }

        // Trust real data more as more months accumulate (full trust after 3 months).
        double w = Math.min(1.0, completed / (double) FULL_CONFIDENCE_MONTHS);
        if (initial.getMonthlyOptionalSpending() <= 0) w = 1.0; // nothing from the questionnaire to blend with

        double[] blended = new double[3];
        for (int p = 0; p < 3; p++) {
            double actual = weightedSum[p] / weightedMonths;
            blended[p] = w * actual + (1 - w) * initial.getPeriodAmount(p);
        }

        BehaviourProfile updated = BehaviourProfile.create(blended[0], blended[1], blended[2]);
        updated.setCompletedMonthsUsed(completed);
        updated.setTopCategory(history.getTopOptionalCategory());
        return updated;
    }

    /** Last month counts 3x, the month before 2x, older months 1x. */
    private double weight(int ageInMonths) {
        if (ageInMonths <= 1) return 3;
        if (ageInMonths == 2) return 2;
        return 1;
    }
}
