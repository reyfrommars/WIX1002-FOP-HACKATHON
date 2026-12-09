/** Student who spends most of their optional money from day 21 onwards. */
public class LateMonthProfile extends BehaviourProfile {
    public LateMonthProfile(double early, double middle, double late) { super(early, middle, late); }

    @Override public String getPatternName() { return "LATE_MONTH"; }

    @Override public String getAdvice() {
        return "This student tends to spend most of their optional money near the end of the month, "
             + "so a purchase now may collide with heavy spending still to come.";
    }
}
