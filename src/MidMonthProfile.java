/** Student who spends most of their optional money in days 11-20. */
public class MidMonthProfile extends BehaviourProfile {
    public MidMonthProfile(double early, double middle, double late) { super(early, middle, late); }

    @Override public String getPatternName() { return "MID_MONTH"; }

    @Override public String getAdvice() {
        return "This student tends to spend most of their optional money in the middle of the month, "
             + "so spending peaks between day 11 and day 20.";
    }
}
