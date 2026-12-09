import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;

/**
 * Connects the data held by the localhost website to Farihin's intelligence classes:
 *
 *   website data --> SessionPosition (Hafsa's boundary) + SpendingHistory
 *                --> BehaviourAnalyzer --> ExpensePredictor --> AffordabilityCalculator
 *
 * Kefin: call assess(...) from /api/assess and from the console menu, and pass
 * Result.toPromptSummary() to AIHelper.
 * Owner: Farihin
 */
public class IntelligenceService {
    private static final int MAX_EXPENSES = 5000;
    /** Setting up in the last days of a month must not blow the estimate up into a huge "monthly" figure. */
    private static final double MIN_REMAINING_FRACTION = 0.20;

    private final BehaviourAnalyzer analyzer = new BehaviourAnalyzer();
    private final ExpensePredictor predictor = new ExpensePredictor();
    private final AffordabilityCalculator calculator = new AffordabilityCalculator();

    private SessionPosition position;                       // null until the website posts a profile
    private FinancialPosition hafsaPosition;                // optional: Hafsa's FinanceManager, once it exists
    private SpendingHistory history = new SpendingHistory();
    private String lastBasis = "NONE";

    /** What the forecast was built from. */
    private static class Forecast {
        double amount;
        String basis;                 // HISTORY | QUESTIONNAIRE | NONE
        BehaviourProfile profile;     // used for pattern name, advice and confidence
    }

    // ------------------------------------------------------------ data in (from localhost)

    public synchronized void loadProfile(String body, LocalDate today) {
        position = SessionPosition.parse(body, today);
    }

    /**
     * Replaces all spending records with the ones in the body. One line each:
     *   expense=2026-11-03|food|12.50|optional      (optional | essential)
     * Nothing is changed unless every line is valid.
     */
    public synchronized void loadExpenses(String body) {
        SpendingHistory fresh = new SpendingHistory();
        String[] lines = body.split("\\r?\\n");
        int added = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            if (!line.startsWith("expense=")) throw new IllegalArgumentException("Malformed expense line " + (i + 1) + ".");
            if (++added > MAX_EXPENSES) throw new IllegalArgumentException("Too many expenses.");
            String[] p = line.substring(8).split("\\|", -1);
            if (p.length != 4) throw new IllegalArgumentException("Expense must be date|category|amount|type.");
            LocalDate date;
            try {
                date = LocalDate.parse(p[0].trim());
            } catch (DateTimeException e) {
                throw new IllegalArgumentException("Invalid expense date: " + p[0]);
            }
            boolean essential;
            if (p[3].trim().equals("essential")) essential = true;
            else if (p[3].trim().equals("optional")) essential = false;
            else throw new IllegalArgumentException("Expense type must be essential or optional.");
            fresh.addRecord(date, p[1], SessionPosition.parseMoney(p[2].trim(), "expense amount"), essential);
        }
        history = fresh;
    }

    public synchronized boolean isReady() { return position != null; }

    /**
     * Optional. Once Hafsa's FinanceManager implements FinancialPosition, Kefin calls this and the
     * funds / savings / essentials come from her class instead of the raw website data.
     */
    public synchronized void useFinancialPosition(FinancialPosition fp) { hafsaPosition = fp; }

    /** Records used for the forecast (Kefin's FileManager saves/reloads these). */
    public synchronized SpendingHistory getHistory() { return history; }

    private FinancialPosition money() { return hafsaPosition != null ? hafsaPosition : position; }

    // ------------------------------------------------------------ forecasting

    private Forecast forecast(LocalDate today) {
        int code = position.getPatternCode();
        Forecast f = new Forecast();

        // 1. Seed profile from the questionnaire.
        //    The website asks for the money still expected THIS MONTH, so convert it to a monthly figure
        //    using the spending pattern (what share of the month's spending is still to come).
        BehaviourProfile unit = analyzer.createInitialProfile(1.0, code);
        double remainingFractionAtSetup = predictor.predictRemainingExpenses(unit, position.getSetupDate());
        double monthly = position.hasEstimate()
                ? position.getEstimate() / Math.max(remainingFractionAtSetup, MIN_REMAINING_FRACTION)
                : 0.0;
        BehaviourProfile seed = analyzer.createInitialProfile(monthly, code);

        // 2. Let real dated records refine it (completed months only).
        BehaviourProfile profile = analyzer.updateProfile(seed, history, today);

        if (profile.getCompletedMonthsUsed() > 0) {
            f.amount = predictor.predictRemainingExpenses(profile, today);
            f.basis = "HISTORY";
            f.profile = profile;
        } else if (position.hasEstimate()) {
            // Not enough history: trust the student's own estimate.
            boolean sameMonth = YearMonth.from(today).equals(YearMonth.from(position.getSetupDate()));
            if (sameMonth && remainingFractionAtSetup > 0) {
                double remainingNow = predictor.predictRemainingExpenses(unit, today);
                f.amount = position.getEstimate() * Math.min(1.0, remainingNow / remainingFractionAtSetup);
            } else if (sameMonth) {
                f.amount = today.equals(position.getSetupDate()) ? position.getEstimate() : 0.0;
            } else {
                f.amount = predictor.predictRemainingExpenses(profile, today); // new month: use the monthly figure
            }
            f.basis = "QUESTIONNAIRE";
            f.profile = profile;
        } else {
            // Nothing to learn from yet. Do not invent a number: forecast is 0 and confidence stays LOW.
            f.amount = 0.0;
            f.basis = "NONE";
            f.profile = unit;   // only used for the pattern name/advice, its amounts are never used
        }
        return f;
    }

    // ------------------------------------------------------------ results

    /** Full assessment of one checkout amount (RM). Throws IllegalStateException if no profile yet. */
    public synchronized AffordabilityCalculator.Result assess(double amount, LocalDate today) {
        if (position == null) throw new IllegalStateException("Profile not set up yet.");
        Forecast f = forecast(today);
        lastBasis = f.basis;
        return calculator.assess(money().getUnreservedFunds(), f.amount, new Purchase(amount), f.profile);
    }

    /** JSON fields for /api/assess: everything from Result plus savings and the forecast basis. */
    public synchronized String assessmentFields(AffordabilityCalculator.Result r) {
        return r.toJsonFields() + String.format(Locale.US,
                ", \"protectedSavings\": %.2f, \"forecastBasis\": \"%s\"",
                money().getProtectedSavings(), lastBasis);
    }

    /** JSON for GET /api/dashboard (fills "Estimated budget", "Protected savings", "Predicted expenses"). */
    public synchronized String dashboardJson(LocalDate today) {
        if (position == null) throw new IllegalStateException("Profile not set up yet.");
        Forecast f = forecast(today);
        double unreserved = money().getUnreservedFunds();
        double budget = Math.max(0, unreserved - f.amount);
        return String.format(Locale.US,
            "{\"currentFunds\": %.2f, \"protectedSavings\": %.2f, \"remainingEssentials\": %.2f, "
          + "\"unreservedFunds\": %.2f, \"predictedExpenses\": %.2f, \"estimatedBudget\": %.2f, "
          + "\"spendingPattern\": \"%s\", \"confidence\": \"%s\", \"forecastBasis\": \"%s\", "
          + "\"advice\": \"%s\", \"expenseRecords\": %d}",
            money().getCurrentFunds(), money().getProtectedSavings(), money().getRemainingEssentials(),
            unreserved, f.amount, budget, f.profile.getPatternName(),
            f.basis.equals("NONE") ? "LOW" : f.profile.getConfidence(), f.basis,
            escape(f.profile.getAdvice()), history.getCount());
    }

    static String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
    }
}
