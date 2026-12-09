import java.util.Locale;

/**
 * Calculates the affordability score (0-100) and risk level.
 * Owner: Farihin
 *
 * Inputs (money definitions, to be confirmed with Hafsa):
 *   unreservedFunds   = current funds - protected savings - remaining essentials
 *   predictedExpenses = optional spending still expected this month (ExpensePredictor)
 *   projectedBalance  = unreservedFunds - predictedExpenses - purchase amount
 */
public class AffordabilityCalculator {
    // Thresholds are proposals - confirm with the team.
    public static final int LOW_RISK_MIN_SCORE = 70;
    public static final int MEDIUM_RISK_MIN_SCORE = 40;
    private static final double CUSHION_TARGET = 0.30; // aim to keep 30% of unreserved funds spare

    /** Structured assessment, ready for the API and for ILMU. */
    public static class Result {
        private final double unreservedFunds, predictedExpenses, purchaseAmount, projectedBalance;
        private final int score;
        private final String riskLevel, confidence, patternName, advice;

        Result(double unreserved, double predicted, double purchase, double projected,
               int score, String riskLevel, String confidence, String patternName, String advice) {
            this.unreservedFunds = unreserved;
            this.predictedExpenses = predicted;
            this.purchaseAmount = purchase;
            this.projectedBalance = projected;
            this.score = score;
            this.riskLevel = riskLevel;
            this.confidence = confidence;
            this.patternName = patternName;
            this.advice = advice;
        }

        public double getUnreservedFunds()   { return unreservedFunds; }
        public double getPredictedExpenses() { return predictedExpenses; }
        public double getPurchaseAmount()    { return purchaseAmount; }
        public double getProjectedBalance()  { return projectedBalance; }
        public int getScore()                { return score; }
        public String getRiskLevel()         { return riskLevel; }
        public String getConfidence()        { return confidence; }
        public String getPatternName()       { return patternName; }
        public String getAdvice()            { return advice; }

        /** Fields for /api/assess. Kefin adds status, currency, amount, protectedSavings, aiExplanation. */
        public String toJsonFields() {
            return String.format(Locale.US,
                "\"affordabilityScore\": %d, \"riskLevel\": \"%s\", \"predictedExpenses\": %.2f, "
              + "\"projectedBalance\": %.2f, \"unreservedFunds\": %.2f, \"confidence\": \"%s\", "
              + "\"spendingPattern\": \"%s\"",
                score, riskLevel, predictedExpenses, projectedBalance, unreservedFunds, confidence, patternName);
        }

        /** Plain-text facts for Kefin to put in the ILMU prompt. */
        public String toPromptSummary() {
            return String.format(Locale.US,
                "Purchase amount: RM%.2f. Funds available after savings and essentials: RM%.2f. "
              + "Predicted optional spending for the rest of the month: RM%.2f. "
              + "Projected balance after purchase: RM%.2f. Affordability score: %d/100. "
              + "Risk level: %s. Prediction confidence: %s. "
              + "Spending pattern: %s. %s "
              + "These numbers were calculated by the Java application; explain them, do not recalculate them.",
                purchaseAmount, unreservedFunds, predictedExpenses, projectedBalance, score, riskLevel, confidence,
                patternName, advice);
        }

        /** Text for the Scanner console menu and the reports. */
        public String toDisplayString() {
            return String.format(Locale.US,
                "Affordability score : %d/100 (%s risk)%n"
              + "Funds after savings and essentials : RM%.2f%n"
              + "Predicted optional spending (rest of month) : RM%.2f%n"
              + "Purchase amount : RM%.2f%n"
              + "Projected balance after purchase : RM%.2f%n"
              + "Spending pattern : %s | Prediction confidence : %s",
                score, riskLevel, unreservedFunds, predictedExpenses, purchaseAmount, projectedBalance,
                patternName, confidence);
        }
    }

    public Result assess(double unreservedFunds, double predictedExpenses, Purchase purchase, String confidence) {
        return assess(unreservedFunds, predictedExpenses, purchase, confidence, "UNKNOWN", "");
    }

    private Result assess(double unreservedFunds, double predictedExpenses, Purchase purchase,
                          String confidence, String patternName, String advice) {
        if (Double.isNaN(unreservedFunds) || Double.isNaN(predictedExpenses) || predictedExpenses < 0) {
            throw new IllegalArgumentException("Invalid financial data for assessment.");
        }
        double projected = unreservedFunds - predictedExpenses - purchase.getAmount();
        int score = calculateScore(unreservedFunds, projected, purchase.getAmount());
        return new Result(unreservedFunds, predictedExpenses, purchase.getAmount(),
                projected, score, classify(score, projected), confidence, patternName, advice);
    }

    public Result assess(double unreservedFunds, double predictedExpenses, Purchase purchase, BehaviourProfile profile) {
        return assess(unreservedFunds, predictedExpenses, purchase, profile.getConfidence(),
                profile.getPatternName(), profile.getAdvice());
    }

    /**
     * Score 0-100.
     * - Cannot afford it (projected balance < 0): 0-25, shrinking as the shortfall grows.
     * - Otherwise: up to 70 points for the cushion left (full marks at 30% of unreserved funds)
     *              + up to 30 points for how small the purchase is relative to unreserved funds.
     */
    int calculateScore(double unreserved, double projected, double purchase) {
        if (unreserved <= 0) return 0;
        if (projected < 0) {
            return (int) Math.round(Math.max(0, 25 * (1 + projected / unreserved)));
        }
        double cushionPts = 70 * Math.min(1.0, projected / (CUSHION_TARGET * unreserved));
        double burdenPts = 30 * (1 - Math.min(1.0, purchase / unreserved));
        return (int) Math.round(cushionPts + burdenPts);
    }

    String classify(int score, double projected) {
        if (projected < 0) return "HIGH";
        if (score >= LOW_RISK_MIN_SCORE) return "LOW";
        if (score >= MEDIUM_RISK_MIN_SCORE) return "MEDIUM";
        return "HIGH";
    }
}
