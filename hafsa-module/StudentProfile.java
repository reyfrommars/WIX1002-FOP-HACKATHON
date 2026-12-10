/**
 * StudentProfile
 * Stores the student's basic financial profile used by SpendSense.
 * Owner: Hafsa Zahid (profile, income, expenses, arrays, validation)
 */
public class StudentProfile {

    private String nickname;
    private double monthlyAllowance;
    private double partTimeIncome;      // 0 if the student has no part-time job
    private double currentFunds;        // confirmed cash available right now
    private double estimatedLivingCosts; // estimated essential costs per month
    private double unpaidEssentials;    // essentials still to be paid this month
    private double protectedSavings;    // amount set aside for goals this month

    public StudentProfile(String nickname, double monthlyAllowance, double partTimeIncome,
                          double currentFunds, double estimatedLivingCosts,
                          double unpaidEssentials, double protectedSavings) {
        this.nickname = nickname;
        this.monthlyAllowance = monthlyAllowance;
        this.partTimeIncome = partTimeIncome;
        this.currentFunds = currentFunds;
        this.estimatedLivingCosts = estimatedLivingCosts;
        this.unpaidEssentials = unpaidEssentials;
        this.protectedSavings = protectedSavings;
    }

    // ---------- Getters ----------
    public String getNickname() { return nickname; }
    public double getMonthlyAllowance() { return monthlyAllowance; }
    public double getPartTimeIncome() { return partTimeIncome; }
    public double getCurrentFunds() { return currentFunds; }
    public double getEstimatedLivingCosts() { return estimatedLivingCosts; }
    public double getUnpaidEssentials() { return unpaidEssentials; }
    public double getProtectedSavings() { return protectedSavings; }

    // ---------- Setters ----------
    public void setNickname(String nickname) { this.nickname = nickname; }
    public void setMonthlyAllowance(double v) { this.monthlyAllowance = v; }
    public void setPartTimeIncome(double v) { this.partTimeIncome = v; }
    public void setCurrentFunds(double v) { this.currentFunds = v; }
    public void setEstimatedLivingCosts(double v) { this.estimatedLivingCosts = v; }
    public void setUnpaidEssentials(double v) { this.unpaidEssentials = v; }
    public void setProtectedSavings(double v) { this.protectedSavings = v; }

    /** Total planned monthly income (allowance + part-time). */
    public double getTotalMonthlyIncome() {
        return monthlyAllowance + partTimeIncome;
    }

    /** Converts the profile to one line for saving in profile.txt. Format: nickname|allowance|partTime|funds|living|unpaid|savings */
    public String toFileString() {
        return nickname + "|" + monthlyAllowance + "|" + partTimeIncome + "|" + currentFunds + "|"
                + estimatedLivingCosts + "|" + unpaidEssentials + "|" + protectedSavings;
    }

    /** Rebuilds a profile from a line written by toFileString(). Returns null if the line is invalid. */
    public static StudentProfile fromFileString(String line) {
        if (line == null) return null;
        String[] p = line.split("\\|");
        if (p.length != 7) return null;
        try {
            return new StudentProfile(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                    Double.parseDouble(p[3]), Double.parseDouble(p[4]),
                    Double.parseDouble(p[5]), Double.parseDouble(p[6]));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String toString() {
        return "Nickname: " + nickname
                + "\nMonthly allowance: RM " + String.format("%.2f", monthlyAllowance)
                + "\nPart-time income: RM " + String.format("%.2f", partTimeIncome)
                + "\nCurrent funds: RM " + String.format("%.2f", currentFunds)
                + "\nEstimated living costs: RM " + String.format("%.2f", estimatedLivingCosts)
                + "\nUnpaid essentials: RM " + String.format("%.2f", unpaidEssentials)
                + "\nProtected savings: RM " + String.format("%.2f", protectedSavings);
    }
}
