import java.time.LocalDate;

/** Quick console test for Farihin's classes. Run: java FarihinScenarioTest */
public class FarihinScenarioTest {
    public static void main(String[] args) {
        BehaviourAnalyzer analyzer = new BehaviourAnalyzer();
        ExpensePredictor predictor = new ExpensePredictor();
        AffordabilityCalculator calc = new AffordabilityCalculator();
        LocalDate today = LocalDate.of(2026, 12, 12);
        Purchase purchase = new Purchase("Headphones", 200, "Electronics");

        System.out.println("=== Scenario 1: questionnaire only (no history) ===");
        run("Student A (early spender)", analyzer.createInitialProfile(600, BehaviourProfile.EARLY),
                600, purchase, today, predictor, calc);
        run("Student B (late spender) ", analyzer.createInitialProfile(600, BehaviourProfile.LATE),
                600, purchase, today, predictor, calc);

        System.out.println("\n=== Scenario 2: 3 months of real late-month records override the questionnaire ===");
        SpendingHistory h = new SpendingHistory();
        int[][] months = {{9, 2026}, {10, 2026}, {11, 2026}};
        for (int[] m : months) {
            h.addRecord(3, m[0], m[1], "Food", 50, false);
            h.addRecord(15, m[0], m[1], "Transport", 50, false);
            h.addRecord(25, m[0], m[1], "Shopping", 300, false);
            h.addRecord(5, m[0], m[1], "Rent", 400, true); // essential: ignored for prediction
        }
        h.addRecord(2, 12, 2026, "Food", 20, false);       // current month: ignored by analyzer
        BehaviourProfile claimedEarly = analyzer.createInitialProfile(400, BehaviourProfile.EARLY);
        BehaviourProfile learned = analyzer.updateProfile(claimedEarly, h, today);
        run("Student C (learned)      ", learned, 600, purchase, today, predictor, calc);

        System.out.println("\n=== Scenario 3: invalid data is rejected ===");
        try { new Purchase(-5); } catch (IllegalArgumentException e) { System.out.println("Rejected: " + e.getMessage()); }

        System.out.println("\n=== Sample for Kefin (/api/assess + ILMU prompt) ===");
        AffordabilityCalculator.Result r = calc.assess(600, 216, purchase, "LOW");
        System.out.println("{" + r.toJsonFields() + "}");
        System.out.println(r.toPromptSummary());
    }

    static void run(String label, BehaviourProfile p, double unreserved, Purchase purchase, LocalDate today,
                    ExpensePredictor predictor, AffordabilityCalculator calc) {
        double predicted = predictor.predictRemainingExpenses(p, today);
        AffordabilityCalculator.Result r = calc.assess(unreserved, predicted, purchase, p);
        System.out.println(label + " -> " + p);
        System.out.printf("   forecast RM%.2f | projected RM%.2f | score %d | risk %s%n",
                predicted, r.getProjectedBalance(), r.getScore(), r.getRiskLevel());
    }
}