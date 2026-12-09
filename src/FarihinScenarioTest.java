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
        for (int i = 0; i < months.length; i++) {
            int m = months[i][0], y = months[i][1];
            h.addRecord(3, m, y, "Food", 50, false);
            h.addRecord(15, m, y, "Transport", 50, false);
            h.addRecord(25, m, y, "Shopping", 300, false);
            h.addRecord(5, m, y, "Rent", 400, true); // essential: ignored for prediction
        }
        h.addRecord(2, 12, 2026, "Food", 20, false); // current month: ignored by analyzer
        BehaviourProfile claimedEarly = analyzer.createInitialProfile(400, BehaviourProfile.EARLY);
        BehaviourProfile learned = analyzer.updateProfile(claimedEarly, h, today);
        run("Student C (learned)      ", learned, 600, purchase, today, predictor, calc);

        System.out.println("\n=== Scenario 3: polymorphism - same call, different subclass behaviour ===");
        BehaviourProfile[] profiles = {
            new EarlyMonthProfile(300, 100, 100), new MidMonthProfile(100, 300, 100),
            new LateMonthProfile(100, 100, 300), new ConsistentProfile(200, 200, 200)
        };
        for (int i = 0; i < profiles.length; i++) {
            System.out.println(profiles[i].getPatternName() + " -> " + profiles[i].getAdvice());
        }

        System.out.println("\n=== Scenario 4: save to / reload from text lines ===");
        String[] lines = h.toFileLines();
        SpendingHistory reloaded = new SpendingHistory();
        for (int i = 0; i < lines.length; i++) reloaded.addFromFileLine(lines[i]);
        System.out.println("Saved " + lines.length + " lines, reloaded " + reloaded.getCount()
                + " records. Sample line: " + lines[0]);
        System.out.println("Top optional category after reload: " + reloaded.getTopOptionalCategory());

        System.out.println("\n=== Scenario 5: invalid data is rejected ===");
        try { new Purchase(-5); } catch (IllegalArgumentException e) { System.out.println("Rejected: " + e.getMessage()); }
        try { h.addRecord(31, 2, 2026, "Food", 10, false); } catch (IllegalArgumentException e) { System.out.println("Rejected: " + e.getMessage()); }
        try { reloaded.addFromFileLine("garbage"); } catch (IllegalArgumentException e) { System.out.println("Rejected: " + e.getMessage()); }

        System.out.println("\n=== Output for Kefin (console menu, /api/assess fields, ILMU prompt) ===");
        BehaviourProfile a = analyzer.createInitialProfile(600, BehaviourProfile.EARLY);
        AffordabilityCalculator.Result r = calc.assess(600, predictor.predictRemainingExpenses(a, today), purchase, a);
        System.out.println(r.toDisplayString());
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
