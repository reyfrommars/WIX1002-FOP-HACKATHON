/** Student who spends most of their optional money in days 1-10. */
public class EarlyMonthProfile extends BehaviourProfile {
    public EarlyMonthProfile(double early, double middle, double late) { super(early, middle, late); }

    @Override public String getPatternName() { return "EARLY_MONTH"; }

    @Override public String getAdvice() {
        return "This student tends to spend most of their optional money early in the month, "
             + "so later in the month spending is usually lighter.";
    }
}
