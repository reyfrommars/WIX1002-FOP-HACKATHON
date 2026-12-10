import java.time.LocalDate;

/**
 * FinanceManager
 * Hafsa's financial-management layer. It holds:
 *   - the student's profile (name, starting funds, monthly essentials),
 *   - the savings goals (plain SavingsGoal[] array + counter),
 *   - the transaction ledger (plain Transaction[] array + counter).
 * No Java Collections are used: every add, search and delete is done with loops.
 *
 * Implements FinancialPosition so the IntelligenceService (Farihin) can use it directly.
 *
 * Balance rule: the student types their "available funds" on the setup date.
 * Every transaction dated ON or AFTER that date changes the balance through the
 * polymorphic getBalanceImpact(). Older transactions are history only: they help the
 * forecast but are already included in the funds the student typed in.
 *
 * Author: Hafsa Zahid
 */
public class FinanceManager implements FinancialPosition {

    public static final int MAX_GOALS = 20;
    private static final int START_CAPACITY = 100;
    private static final int MAX_YEARS_BACK = 5;

    // ---------------- profile ----------------
    private String profileText = null;      // the profile exactly as received, kept for saving
    private LocalDate setupDate = null;
    private String studentName = "";
    private double startingFunds = 0;
    private double monthlyEssentials = 0;

    // ---------------- savings goals ----------------
    private SavingsGoal[] goals = new SavingsGoal[MAX_GOALS];
    private int goalCount = 0;

    // ---------------- transactions ----------------
    private Transaction[] transactions = new Transaction[START_CAPACITY];
    private int count = 0;
    private int nextId = 1;

    // =====================================================================
    // PROFILE
    // =====================================================================

    /**
     * Validates and stores the profile (website format, see SessionPosition).
     * Goals in the text replace the current goals. Nothing changes if anything is invalid.
     * @throws IllegalArgumentException if the profile text is invalid
     */
    public synchronized void setProfile(String text, LocalDate setup) {
        SessionPosition parsed = SessionPosition.parse(text, setup);   // validates every field

        // build the new goals first, so a bad goal leaves the old profile untouched
        SavingsGoal[] newGoals = new SavingsGoal[MAX_GOALS];
        for (int i = 0; i < parsed.getGoalCount(); i++) {
            try {
                newGoals[i] = new SavingsGoal(parsed.getGoalName(i),
                        parsed.getGoalTarget(i), parsed.getGoalSaved(i));
            } catch (InvalidTransactionException e) {
                throw new IllegalArgumentException(e.getMessage());
            }
        }

        profileText = text;
        setupDate = setup;
        studentName = parsed.getName();
        startingFunds = parsed.getCurrentFunds();
        monthlyEssentials = parsed.getRemainingEssentials();
        goals = newGoals;
        goalCount = parsed.getGoalCount();
    }

    public synchronized boolean hasProfile()      { return profileText != null; }
    public synchronized String getProfileText()   { return profileText; }
    public synchronized LocalDate getSetupDate()  { return setupDate; }
    public synchronized String getStudentName()   { return studentName; }
    public synchronized double getStartingFunds() { return startingFunds; }

    // =====================================================================
    // FINANCIAL POSITION
    // =====================================================================

    /** Starting funds plus the impact of every transaction since the setup date. */
    @Override
    public synchronized double getCurrentFunds() {
        double funds = startingFunds;
        for (int i = 0; i < count; i++) {
            if (isSinceSetup(transactions[i])) {
                funds += transactions[i].getBalanceImpact();   // income +, expense -
            }
        }
        return funds;
    }

    /** Total money already set aside in savings goals. */
    @Override
    public synchronized double getProtectedSavings() {
        double total = 0;
        for (int i = 0; i < goalCount; i++) {
            total += goals[i].getSaved();
        }
        return total;
    }

    /** Monthly essentials minus essential expenses already paid since setup (never below 0). */
    @Override
    public synchronized double getRemainingEssentials() {
        double paid = 0;
        for (int i = 0; i < count; i++) {
            if (transactions[i] instanceof Expense && isSinceSetup(transactions[i])) {
                Expense e = (Expense) transactions[i];
                if (e.isEssential()) {
                    paid += e.getAmount();
                }
            }
        }
        double remaining = monthlyEssentials - paid;
        return remaining < 0 ? 0 : remaining;
    }

    /** True if the transaction is on or after the setup date. */
    private boolean isSinceSetup(Transaction t) {
        return setupDate != null && !t.getDate().isBefore(setupDate);
    }

    // =====================================================================
    // TRANSACTIONS: add
    // =====================================================================

    /** Records money received. */
    public synchronized Income addIncome(LocalDate date, double amount, String source)
            throws InvalidTransactionException {
        validateDate(date);
        Income income = new Income(formatId(nextId), date, amount, source, Transaction.FROM_APP);
        append(income);
        nextId++;               // ID is only used up once the income is valid and stored
        return income;
    }

    /** Records money spent. */
    public synchronized Expense addExpense(LocalDate date, double amount, String category, boolean essential,
                                           String description) throws InvalidTransactionException {
        validateDate(date);
        Expense expense = new Expense(formatId(nextId), date, amount, description,
                Transaction.FROM_APP, category, essential);
        append(expense);
        nextId++;
        return expense;
    }

    /** Adds a transaction read back from the data file, keeping its saved ID. */
    public synchronized void addLoaded(Transaction t) throws InvalidTransactionException {
        if (findTransactionIndex(t.getId()) != -1) {
            throw new InvalidTransactionException("Duplicate transaction ID " + t.getId());
        }
        append(t);
        int number = Integer.parseInt(t.getId().substring(1));   // "T0007" -> 7
        if (number >= nextId) {
            nextId = number + 1;
        }
    }

    /** Puts a transaction at the end of the array, growing the array if it is full. */
    private void append(Transaction t) {
        if (count == transactions.length) {
            growTransactionArray();
        }
        transactions[count] = t;
        count++;
    }

    /** Doubles the array size and copies every element across with a loop. */
    private void growTransactionArray() {
        Transaction[] bigger = new Transaction[transactions.length * 2];
        for (int i = 0; i < count; i++) {
            bigger[i] = transactions[i];
        }
        transactions = bigger;
    }

    // =====================================================================
    // TRANSACTIONS: search and delete
    // =====================================================================

    /** Linear search by ID (case-insensitive). Returns the index, or -1 if not found. */
    private int findTransactionIndex(String id) {
        for (int i = 0; i < count; i++) {
            if (transactions[i].getId().equalsIgnoreCase(id)) {
                return i;
            }
        }
        return -1;
    }

    /** Deletes by ID. Later elements shift one place left so the array has no gaps. */
    public synchronized boolean removeTransaction(String id) {
        int index = findTransactionIndex(id);
        if (index == -1) {
            return false;
        }
        removeAt(index);
        return true;
    }

    private void removeAt(int index) {
        for (int i = index; i < count - 1; i++) {
            transactions[i] = transactions[i + 1];
        }
        count--;
        transactions[count] = null;
    }

    public synchronized int getTransactionCount() { return count; }

    public synchronized Transaction getTransaction(int i) {
        if (i < 0 || i >= count) {
            throw new IndexOutOfBoundsException("No transaction at " + i);
        }
        return transactions[i];
    }

    // =====================================================================
    // WEBSITE SYNC
    // =====================================================================

    /**
     * The website always sends its WHOLE expense list, one per line:
     *     expense=date|category|amount|essential/optional
     * Old website expenses are replaced; expenses typed in the console are kept.
     * Every line is checked first, so nothing changes unless the whole list is valid.
     * @return how many expenses were received
     */
    public synchronized int replaceWebsiteExpenses(String body) throws InvalidTransactionException {
        String[] lines = body.split("\\r?\\n");
        Expense[] incoming = new Expense[lines.length];
        int received = 0;
        int id = nextId;

        // step 1: validate every line and build the new expenses
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            incoming[received] = parseWebsiteExpense(line, i + 1, formatId(id));
            received++;
            id++;
        }

        // step 2: remove the old website expenses (index only moves on when nothing was removed)
        int i = 0;
        while (i < count) {
            if (transactions[i].getOrigin().equals(Transaction.FROM_WEBSITE)) {
                removeAt(i);
            } else {
                i++;
            }
        }

        // step 3: add the new ones
        for (int k = 0; k < received; k++) {
            append(incoming[k]);
        }
        nextId = id;
        return received;
    }

    /** Turns one "expense=..." line from the website into an Expense, or throws. */
    private Expense parseWebsiteExpense(String line, int lineNumber, String id)
            throws InvalidTransactionException {
        if (!line.startsWith("expense=")) {
            throw new InvalidTransactionException("Malformed expense line " + lineNumber + ".");
        }
        String[] parts = line.substring("expense=".length()).split("\\|", -1);
        if (parts.length != 4) {
            throw new InvalidTransactionException("Expense must be date|category|amount|type.");
        }

        LocalDate date;
        double amount;
        try {
            date = LocalDate.parse(parts[0].trim());
            amount = Double.parseDouble(parts[2].trim());
        } catch (RuntimeException e) {
            throw new InvalidTransactionException("Invalid date or amount on expense line " + lineNumber + ".");
        }

        String type = parts[3].trim();
        if (!type.equals("essential") && !type.equals("optional")) {
            throw new InvalidTransactionException("Expense type must be essential or optional.");
        }
        validateDate(date);
        return new Expense(id, date, amount, "", Transaction.FROM_WEBSITE, parts[1], type.equals("essential"));
    }

    // =====================================================================
    // FORECAST, REPORTS AND TOTALS
    // =====================================================================

    /** All expenses as a SpendingHistory, so the forecast can learn from them. */
    public synchronized SpendingHistory toSpendingHistory() {
        SpendingHistory history = new SpendingHistory();
        for (int i = 0; i < count; i++) {
            if (transactions[i] instanceof Expense) {
                Expense e = (Expense) transactions[i];
                history.addRecord(e.getDate(), e.getCategory(), e.getAmount(), e.isEssential());
            }
        }
        return history;
    }

    /** Total income received between two dates (inclusive). */
    public synchronized double totalIncome(LocalDate from, LocalDate to) {
        return sumBetween(from, to, true);
    }

    /** Total spending between two dates (inclusive). */
    public synchronized double totalExpenses(LocalDate from, LocalDate to) {
        return sumBetween(from, to, false);
    }

    private double sumBetween(LocalDate from, LocalDate to, boolean wantIncome) {
        double sum = 0;
        for (int i = 0; i < count; i++) {
            Transaction t = transactions[i];
            if (!isBetween(t.getDate(), from, to)) continue;
            boolean isIncome = t.getBalanceImpact() > 0;
            if (isIncome == wantIncome) {
                sum += t.getAmount();
            }
        }
        return sum;
    }

    /**
     * Spending per category between two dates. Fills names[k] and totals[k]
     * (the caller provides both arrays) and returns how many categories were found.
     */
    public synchronized int categoryTotals(LocalDate from, LocalDate to, String[] names, double[] totals) {
        int found = 0;
        for (int i = 0; i < count; i++) {
            if (!(transactions[i] instanceof Expense)) continue;
            Expense e = (Expense) transactions[i];
            if (!isBetween(e.getDate(), from, to)) continue;

            int index = -1;
            for (int k = 0; k < found; k++) {
                if (names[k].equalsIgnoreCase(e.getCategory())) index = k;
            }
            if (index == -1) {
                if (found == names.length) continue;     // no room for another category
                names[found] = e.getCategory();
                index = found;
                found++;
            }
            totals[index] += e.getAmount();
        }
        return found;
    }

    private boolean isBetween(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    // =====================================================================
    // SAVINGS GOALS
    // =====================================================================

    public synchronized int getGoalCount() { return goalCount; }

    public synchronized SavingsGoal getGoal(int i) {
        if (i < 0 || i >= goalCount) {
            throw new IndexOutOfBoundsException("No goal at " + i);
        }
        return goals[i];
    }

    public synchronized void addGoal(SavingsGoal goal) throws InvalidTransactionException {
        if (goalCount >= MAX_GOALS) {
            throw new InvalidTransactionException("Too many savings goals (max " + MAX_GOALS + ").");
        }
        goals[goalCount] = goal;
        goalCount++;
    }

    /** Replaces all goals with the website's list. Lines: goal=name|target|saved */
    public synchronized void replaceGoals(String body) throws InvalidTransactionException {
        SavingsGoal[] fresh = new SavingsGoal[MAX_GOALS];
        int n = 0;
        String[] lines = body.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            if (!line.startsWith("goal=")) {
                throw new InvalidTransactionException("Malformed goal line " + (i + 1) + ".");
            }
            if (n >= MAX_GOALS) {
                throw new InvalidTransactionException("Too many savings goals (max " + MAX_GOALS + ").");
            }
            fresh[n] = SavingsGoal.fromFileLine(line.substring("goal=".length()));
            n++;
        }
        goals = fresh;
        goalCount = n;
    }

    /** Moves spendable money into a goal: funds stay the same, protected savings go up. */
    public synchronized void contributeToGoal(int index, double amount) throws InvalidTransactionException {
        if (index < 0 || index >= goalCount) {
            throw new InvalidTransactionException("No such savings goal.");
        }
        if (!(amount > 0) || amount > Transaction.MAX_AMOUNT) {
            throw new InvalidTransactionException("Contribution must be a positive amount.");
        }
        if (amount > getUnreservedFunds()) {
            throw new InvalidTransactionException("Not enough unreserved funds for this contribution.");
        }
        goals[index].addToSaved(amount);
    }

    /** Empties the goals before they are reloaded from file. */
    public synchronized void clearGoalsForLoad() {
        goals = new SavingsGoal[MAX_GOALS];
        goalCount = 0;
    }

    // =====================================================================
    // HELPERS
    // =====================================================================

    /** 7 -> "T0007" */
    private String formatId(int number) {
        return String.format("T%04d", number);
    }

    /** Dates must exist, not be in the future, and not be more than 5 years old. */
    private void validateDate(LocalDate date) throws InvalidTransactionException {
        if (date == null) {
            throw new InvalidTransactionException("Date is required.");
        }
        if (date.isAfter(LocalDate.now())) {
            throw new InvalidTransactionException("Date cannot be in the future.");
        }
        if (date.isBefore(LocalDate.now().minusYears(MAX_YEARS_BACK))) {
            throw new InvalidTransactionException("Date is too far in the past.");
        }
    }
}
