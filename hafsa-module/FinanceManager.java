/**
 * FinanceManager
 * Holds the student profile plus income and expense records using PLAIN
 * ARRAYS with separate integer counters (no ArrayList / HashMap), as the
 * brief requires. Provides add, search, delete (with loops) and totals.
 * Owner: Hafsa Zahid
 */
public class FinanceManager {

    public static final int MAX_RECORDS = 500;

    private StudentProfile profile;

    private Income[] incomes = new Income[MAX_RECORDS];
    private int incomeCount = 0;
    private int nextIncomeId = 1;

    private Expense[] expenses = new Expense[MAX_RECORDS];
    private int expenseCount = 0;
    private int nextExpenseId = 1;

    // ================= PROFILE =================

    public StudentProfile getProfile() { return profile; }

    public boolean hasProfile() { return profile != null; }

    /**
     * Validates and stores a new profile.
     * @return null if saved, otherwise an error message explaining what is wrong.
     */
    public String createProfile(String nickname, double allowance, double partTime,
                                double funds, double livingCosts, double unpaid, double savings) {
        if (!Validator.isValidNickname(nickname)) return "Nickname must be 1-30 characters with no '|'.";
        if (!Validator.isValidNonNegativeAmount(allowance)) return "Allowance must be 0 or more.";
        if (!Validator.isValidNonNegativeAmount(partTime)) return "Part-time income must be 0 or more.";
        if (!Validator.isValidNonNegativeAmount(funds)) return "Current funds must be 0 or more.";
        if (!Validator.isValidNonNegativeAmount(livingCosts)) return "Living costs must be 0 or more.";
        if (!Validator.isValidNonNegativeAmount(unpaid)) return "Unpaid essentials must be 0 or more.";
        if (!Validator.isValidNonNegativeAmount(savings)) return "Protected savings must be 0 or more.";
        profile = new StudentProfile(nickname.trim(), allowance, partTime, funds, livingCosts, unpaid, savings);
        return null;
    }

    /** Used by FileManager when loading from profile.txt. */
    public void setProfile(StudentProfile p) { this.profile = p; }

    // ================= INCOME =================

    /** Adds an income record. Returns the new id, or -1 if invalid / array full. */
    public int addIncome(String source, double amount, String date) {
        if (incomeCount >= MAX_RECORDS) return -1;
        if (!Validator.isValidText(source) || !Validator.isValidPositiveAmount(amount)
                || !Validator.isValidDate(date)) return -1;
        incomes[incomeCount] = new Income(nextIncomeId, source.trim(), amount, date);
        incomeCount++;
        nextIncomeId++;
        return nextIncomeId - 1;
    }

    /** Adds an income loaded from file (keeps its saved id). */
    public boolean loadIncome(Income inc) {
        if (inc == null || incomeCount >= MAX_RECORDS) return false;
        incomes[incomeCount++] = inc;
        if (inc.getId() >= nextIncomeId) nextIncomeId = inc.getId() + 1;
        return true;
    }

    /** Linear search by id. Returns index or -1. */
    public int findIncomeIndex(int id) {
        for (int i = 0; i < incomeCount; i++) {
            if (incomes[i].getId() == id) return i;
        }
        return -1;
    }

    /** Deletes by id, shifting later elements left. */
    public boolean deleteIncome(int id) {
        int idx = findIncomeIndex(id);
        if (idx == -1) return false;
        for (int i = idx; i < incomeCount - 1; i++) {
            incomes[i] = incomes[i + 1];
        }
        incomes[incomeCount - 1] = null;
        incomeCount--;
        return true;
    }

    public double getTotalIncome() {
        double total = 0;
        for (int i = 0; i < incomeCount; i++) total += incomes[i].getAmount();
        return total;
    }

    public Income[] getIncomes() { return incomes; }
    public int getIncomeCount() { return incomeCount; }

    // ================= EXPENSES =================

    /** Adds an expense. Returns the new id, or -1 if invalid / array full. */
    public int addExpense(String description, String category, double amount,
                          String date, boolean essential) {
        if (expenseCount >= MAX_RECORDS) return -1;
        if (!Validator.isValidText(description) || !Validator.isValidCategory(category)
                || !Validator.isValidPositiveAmount(amount) || !Validator.isValidDate(date)) return -1;
        expenses[expenseCount] = new Expense(nextExpenseId, description.trim(),
                normaliseCategory(category), amount, date, essential);
        expenseCount++;
        nextExpenseId++;
        return nextExpenseId - 1;
    }

    /** Adds an expense loaded from file (keeps its saved id). */
    public boolean loadExpense(Expense e) {
        if (e == null || expenseCount >= MAX_RECORDS) return false;
        expenses[expenseCount++] = e;
        if (e.getId() >= nextExpenseId) nextExpenseId = e.getId() + 1;
        return true;
    }

    public int findExpenseIndex(int id) {
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getId() == id) return i;
        }
        return -1;
    }

    public Expense getExpenseById(int id) {
        int idx = findExpenseIndex(id);
        return idx == -1 ? null : expenses[idx];
    }

    public boolean deleteExpense(int id) {
        int idx = findExpenseIndex(id);
        if (idx == -1) return false;
        for (int i = idx; i < expenseCount - 1; i++) {
            expenses[i] = expenses[i + 1];
        }
        expenses[expenseCount - 1] = null;
        expenseCount--;
        return true;
    }

    /** Returns a new array (exact size) of expenses whose category matches. */
    public Expense[] searchByCategory(String category) {
        int matches = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getCategory().equalsIgnoreCase(category)) matches++;
        }
        Expense[] result = new Expense[matches];
        int j = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getCategory().equalsIgnoreCase(category)) result[j++] = expenses[i];
        }
        return result;
    }

    /** Returns expenses whose description contains the keyword (case-insensitive). */
    public Expense[] searchByKeyword(String keyword) {
        String k = keyword.toLowerCase();
        int matches = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getDescription().toLowerCase().contains(k)) matches++;
        }
        Expense[] result = new Expense[matches];
        int j = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].getDescription().toLowerCase().contains(k)) result[j++] = expenses[i];
        }
        return result;
    }

    public double getTotalExpenses() {
        double total = 0;
        for (int i = 0; i < expenseCount; i++) total += expenses[i].getAmount();
        return total;
    }

    public double getTotalEssentialExpenses() {
        double total = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (expenses[i].isEssential()) total += expenses[i].getAmount();
        }
        return total;
    }

    public double getTotalDiscretionaryExpenses() {
        double total = 0;
        for (int i = 0; i < expenseCount; i++) {
            if (!expenses[i].isEssential()) total += expenses[i].getAmount();
        }
        return total;
    }

    /** Totals per category, same order as Expense.CATEGORIES. */
    public double[] getTotalsByCategory() {
        double[] totals = new double[Expense.CATEGORIES.length];
        for (int i = 0; i < expenseCount; i++) {
            for (int c = 0; c < Expense.CATEGORIES.length; c++) {
                if (Expense.CATEGORIES[c].equalsIgnoreCase(expenses[i].getCategory())) {
                    totals[c] += expenses[i].getAmount();
                    break;
                }
            }
        }
        return totals;
    }

    /** Sorts expenses by amount, largest first (bubble sort, in place). */
    public void sortExpensesByAmountDesc() {
        for (int i = 0; i < expenseCount - 1; i++) {
            for (int j = 0; j < expenseCount - 1 - i; j++) {
                if (expenses[j].getAmount() < expenses[j + 1].getAmount()) {
                    Expense tmp = expenses[j];
                    expenses[j] = expenses[j + 1];
                    expenses[j + 1] = tmp;
                }
            }
        }
    }

    public Expense[] getExpenses() { return expenses; }
    public int getExpenseCount() { return expenseCount; }

    // ================= BUDGET HELPERS (used by AffordabilityCalculator) =================

    /**
     * Discretionary budget from the monthly plan:
     * income - essential living costs - protected savings - discretionary already spent.
     */
    public double getPlannedDiscretionaryBudget() {
        if (profile == null) return 0;
        return profile.getTotalMonthlyIncome() - profile.getEstimatedLivingCosts()
                - profile.getProtectedSavings() - getTotalDiscretionaryExpenses();
    }

    /**
     * Discretionary budget from actual cash:
     * current funds - unpaid essentials - protected savings.
     */
    public double getCashDiscretionaryBudget() {
        if (profile == null) return 0;
        return profile.getCurrentFunds() - profile.getUnpaidEssentials() - profile.getProtectedSavings();
    }

    /**
     * Available discretionary budget = the SMALLER of plan and cash,
     * so we never double-count and never allow spending money the student doesn't have.
     */
    public double getAvailableDiscretionaryBudget() {
        double plan = getPlannedDiscretionaryBudget();
        double cash = getCashDiscretionaryBudget();
        return plan < cash ? plan : cash;
    }

    // ================= helpers =================

    private String normaliseCategory(String category) {
        for (int i = 0; i < Expense.CATEGORIES.length; i++) {
            if (Expense.CATEGORIES[i].equalsIgnoreCase(category.trim())) return Expense.CATEGORIES[i];
        }
        return "Other";
    }
}
