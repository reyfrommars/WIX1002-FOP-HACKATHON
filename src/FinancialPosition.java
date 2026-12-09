/**
 * The seam between Hafsa's financial-management classes and Farihin's intelligence classes.
 *
 * Farihin's code only needs three numbers describing the student's CURRENT position.
 * Today SessionPosition supplies them from the data the website sends to localhost.
 * When Hafsa's FinanceManager is finished, she can simply write
 *     public class FinanceManager implements FinancialPosition { ... }
 * and Kefin passes it to IntelligenceService - nothing else has to change.
 */
public interface FinancialPosition {

    /** Money the student has right now (includes money already set aside for savings). */
    double getCurrentFunds();

    /** Total already saved across all savings goals (protected, not spendable). */
    double getProtectedSavings();

    /** Essential expenses still to be paid this month. */
    double getRemainingEssentials();

    /**
     * Funds left after reserved commitments. Savings and essentials are each subtracted
     * exactly once, so the forecast (optional spending only) never double-counts them.
     */
    default double getUnreservedFunds() {
        return getCurrentFunds() - getProtectedSavings() - getRemainingEssentials();
    }
}
