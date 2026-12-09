import java.time.LocalDate;

/**
 * The student's profile exactly as the localhost website sends it to POST /api/profile.
 * Plain-text format, one "key=value" per line (parsed with String methods, plain arrays):
 *
 *   name=Ali
 *   availableFunds=800
 *   essentialExpenses=150
 *   pattern=early            (early | middle | late | even | unsure)
 *   estimate=200             (optional: other expected spending for the rest of this month)
 *   goal=Laptop|1500|300     (name|targetAmount|alreadySaved, repeated, max 20)
 *
 * Owner: Farihin (adapter). Implements FinancialPosition for Hafsa's side of the boundary.
 */
public class SessionPosition implements FinancialPosition {
    public static final int MAX_GOALS = 20;
    private static final double MAX_MONEY = 1_000_000_000.0;

    private String name = "";
    private double funds;
    private double essentials;
    private int pattern = BehaviourProfile.CONSISTENT;
    private double estimate = Double.NaN;   // NaN = student left it blank
    private LocalDate setupDate;

    private final String[] goalNames = new String[MAX_GOALS];
    private final double[] goalTargets = new double[MAX_GOALS];
    private final double[] goalSaved = new double[MAX_GOALS];
    private int goalCount = 0;

    private SessionPosition() { }

    /** Parses the text body. Throws IllegalArgumentException with a short message if anything is invalid. */
    public static SessionPosition parse(String body, LocalDate today) {
        SessionPosition p = new SessionPosition();
        p.setupDate = today;
        boolean haveFunds = false, haveEssentials = false, havePattern = false;

        String[] lines = body.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            int eq = line.indexOf('=');
            if (eq <= 0) throw new IllegalArgumentException("Malformed profile line " + (i + 1) + ".");
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();

            switch (key) {
                case "name":
                    p.name = value.length() > 100 ? value.substring(0, 100) : value;
                    break;
                case "availableFunds":
                    p.funds = parseMoney(value, "availableFunds");
                    haveFunds = true;
                    break;
                case "essentialExpenses":
                    p.essentials = parseMoney(value, "essentialExpenses");
                    haveEssentials = true;
                    break;
                case "pattern":
                    p.pattern = parsePattern(value);
                    havePattern = true;
                    break;
                case "estimate":
                    if (!value.isEmpty()) p.estimate = parseMoney(value, "estimate");
                    break;
                case "goal":
                    p.addGoal(value);
                    break;
                default:
                    throw new IllegalArgumentException("Unknown profile field: " + key);
            }
        }
        if (!haveFunds || !haveEssentials || !havePattern) {
            throw new IllegalArgumentException("Profile must include availableFunds, essentialExpenses and pattern.");
        }
        return p;
    }

    private void addGoal(String value) {
        if (goalCount >= MAX_GOALS) throw new IllegalArgumentException("Too many savings goals (max " + MAX_GOALS + ").");
        String[] parts = value.split("\\|", -1);
        if (parts.length < 3) throw new IllegalArgumentException("Savings goal must be name|target|saved.");
        goalNames[goalCount] = parts[0].trim();
        goalTargets[goalCount] = parseMoney(parts[1].trim(), "goal target");
        goalSaved[goalCount] = parseMoney(parts[2].trim(), "goal saved amount");
        goalCount++;
    }

    static double parseMoney(String text, String field) {
        double v;
        try {
            v = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number for " + field + ".");
        }
        if (Double.isNaN(v) || Double.isInfinite(v) || v < 0 || v > MAX_MONEY) {
            throw new IllegalArgumentException("Invalid amount for " + field + ".");
        }
        return v;
    }

    /** Website radio values -> BehaviourProfile questionnaire codes. */
    private static int parsePattern(String value) {
        switch (value) {
            case "early":  return BehaviourProfile.EARLY;
            case "middle": return BehaviourProfile.MIDDLE;
            case "late":   return BehaviourProfile.LATE;
            case "even":
            case "unsure": return BehaviourProfile.CONSISTENT;
            default: throw new IllegalArgumentException("Unknown spending pattern: " + value);
        }
    }

    // ---- FinancialPosition ----
    @Override public double getCurrentFunds()       { return funds; }
    @Override public double getRemainingEssentials() { return essentials; }

    @Override public double getProtectedSavings() {
        double total = 0;
        for (int i = 0; i < goalCount; i++) total += goalSaved[i];
        return total;
    }

    // ---- questionnaire answers used by Farihin's classes ----
    public int getPatternCode()       { return pattern; }
    public boolean hasEstimate()      { return !Double.isNaN(estimate); }
    public double getEstimate()       { return estimate; }
    public LocalDate getSetupDate()   { return setupDate; }
    public String getName()           { return name; }
    public int getGoalCount()         { return goalCount; }
    public String getGoalName(int i)  { return goalNames[i]; }
    public double getGoalTarget(int i){ return goalTargets[i]; }
    public double getGoalSaved(int i) { return goalSaved[i]; }
}
