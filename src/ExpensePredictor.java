import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Predicts the OPTIONAL spending still expected for the rest of this month.
 * Essentials are excluded on purpose: Hafsa's "unreserved funds" already
 * subtract remaining essentials, so including them here would double-count.
 * Owner: Farihin
 */
public class ExpensePredictor {

    /**
     * @param today days AFTER today count as "remaining" (log today's expenses before predicting).
     */
    public double predictRemainingExpenses(BehaviourProfile profile, LocalDate today) {
        int daysInMonth = YearMonth.from(today).lengthOfMonth();
        int[] start = {1, 11, 21};
        int[] end = {10, 20, daysInMonth};
        int day = today.getDayOfMonth();

        double total = 0;
        for (int p = 0; p < 3; p++) {
            int length = end[p] - start[p] + 1;
            int remainingDays = Math.max(0, end[p] - Math.max(day, start[p] - 1));
            total += profile.getPeriodAmount(p) * remainingDays / length;
        }
        return total;
    }
}
