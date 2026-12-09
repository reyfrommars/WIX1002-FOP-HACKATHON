/** Student whose spending is spread fairly evenly through the month. */
public class ConsistentProfile extends BehaviourProfile {
    public ConsistentProfile(double early, double middle, double late) { super(early, middle, late); }

    @Override public String getPatternName() { return "CONSISTENT"; }

    @Override public String getAdvice() {
        return "This student spends fairly evenly across the month, so timing has little effect on the forecast.";
    }
}
