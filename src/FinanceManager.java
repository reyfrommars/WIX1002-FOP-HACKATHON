import java.time.LocalDate;

/**
 * Hafsa's financial-management layer: the student's profile, savings goals and the
 * transaction ledger (plain Transaction[] array + counter).
 *
 * Implements FinancialPosition, so Farihin's IntelligenceService can use it directly:
 *   intelligence.useFinancialPosition(financeManager);
 *
 * Balance rule: the website asks for "available funds" on the setup date. Every transaction
 * dated ON or AFTER that date changes the balance (polymorphic getBalanceImpact()).
 * Older transactions are history only: they teach the forecast but are already reflected
 * in the funds the student typed in.
 */
public class FinanceManager implements FinancialPosition {
    public static final int MAX_GOALS = 20;

    // ---- profile ----
    private String profileText = null;           // exactly what the website sent (kept for saving)
    private LocalDate setupDate = null;
    private String studentName = "";
    private double startingFunds = 0;
    private double monthlyEssentials = 0;

    // ---- savings goals ----
    private SavingsGoal[] goals = new SavingsGoal[MAX_GOALS];
    private int goalCount = 0;

    // ---- transactions ----
    private Transaction[] transactions = new Transaction[100];
    private int count = 0;
    private int nextId = 1;

    // ============================================================ profile

    /**
     * Stores the profile text in the website's format (see SessionPosition) and replaces the goals
     * with the goal= lines it contains. Throws IllegalArgumentException if the text is invalid.
     */
    public synchronized void setProfile(String text, LocalDate setup) {
        SessionPosition parsed = SessionPosition.parse(text, setup);   // validates everything
        SavingsGoal[] newGoals = new SavingsGoal[MAX_GOALS];
        for (int i = 0; i < parsed.getGoalCount(); i++) {
            try {
                newGoals[i] = new SavingsGoal(parsed.getGoalName(i), parsed.getGoalTarget(i), parsed.getGoalSaved(i));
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

    // ============================================================ FinancialPosition

    /** Starting funds + every transaction since the setup date (Income adds, Expense subtracts). */
    @Override
    public synchronized double getCurrentFunds() {
        double funds = startingFunds;
        for (int i = 0; i < count; i++) {
            if (countsTowardsBalance(transactions[i])) {
                funds += transactions[i].getBalanceImpact();    // polymorphism: no instanceof needed
            }
        }
        return funds;
    }

    @Override
    public synchronized double getProtectedSavings() {
        double total = 0;
        for (int i = 0; i < goalCount; i++) total += goals[i].getSaved();
        return total;
    }

    /** Essentials still to pay = monthly essentials - essential expenses already paid since setup. */
    @Override
    public synchronized double getRemainingEssentials() {
        double paid = 0;
        for (int i = 0; i < count; i++) {
            if (transactions[i] instanceof Expense && countsTowardsBalance(transactions[i])) {
                Expense e = (Expense) transactions[i];
                if (e.isEssential()) paid += e.getAmount();
            }
        }
        return Math.max(0, monthlyEssentials - paid);
    }

    private boolean countsTowardsBalance(Transaction t) {
        return setupDate != null && !t.getDate().isBefore(setupDate);
    }

    // ============================================================ transactions

    /** ID for the next transaction. Only "used up" once the transaction is valid and added. */
    private String peekId() {
        return String.format("T%04d", nextId);
    }

    private void checkDate(LocalDate date) throws InvalidTransactionException {
        if (date == null) throw new InvalidTransactionException("Date is required.");
        if (date.isAfter(LocalDate.now())) throw new InvalidTransactionException("Date cannot be in the future.");
        if (date.isBefore(LocalDate.now().minusYears(5))) throw new InvalidTransactionException("Date is too far in the past.");
    }

    public synchronized Income addIncome(LocalDate date, double amount, String source) throws InvalidTransactionException {
        checkDate(date);
        Income income = new Income(peekId(), date, amount, source, Transaction.FROM_APP);
        add(income);
        nextId++;
        return income;
    }

    public synchronized Expense addExpense(LocalDate date, double amount, String category, boolean essential,
                                           String description) throws InvalidTransactionException {
        checkDate(date);
        Expense expense = new Expense(peekId(), date, amount, description, Transaction.FROM_APP, category, essential);
        add(expense);
        nextId++;
        return expense;
    }

    /** Used when reloading from file: keeps the saved ID. */
    public synchronized void addLoaded(Transaction t) throws InvalidTransactionException {
        if (findIndex(t.getId()) != -1) throw new InvalidTransactionException("Duplicate transaction ID " + t.getId());
        add(t);
        int number = Integer.parseInt(t.getId().substring(1));
        if (number >= nextId) nextId = number + 1;
    }

    private void add(Transaction t) {
        if (count == transactions.length) {
            Transaction[] bigger = new Transaction[transactions.length * 2];
            for (int i = 0; i < count; i++) bigger[i] = transactions[i];
            transactions = bigger;
        }
        transactions[count++] = t;
    }

    public synchronized boolean removeTransaction(String id) {
        int idx = findIndex(id);
        if (idx == -1) return false;
        for (int i = idx; i < count - 1; i++) transactions[i] = transactions[i + 1];
        transactions[--count] = null;
        return true;
    }

    private int findIndex(String id) {
        for (int i = 0; i < count; i++) {
            if (transactions[i].getId().equalsIgnoreCase(id)) return i;
        }
        return -1;
    }

    /**
     * The website always sends its WHOLE expense list (expense=date|category|amount|essential/optional).
     * Replace the old website expenses with it; expenses typed in the console are kept.
     * Nothing changes unless every line is valid.
     */
    public synchronized int replaceWebsiteExpenses(String body) throws InvalidTransactionException {
        String[] lines = body.split("\\r?\\n");
        Expense[] incoming = new Expense[lines.length];
        int n = 0;
        int id = nextId;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            if (!line.startsWith("expense=")) throw new InvalidTransactionException("Malformed expense line " + (i + 1) + ".");
            String[] p = line.substring(8).split("\\|", -1);
            if (p.length != 4) throw new InvalidTransactionException("Expense must be date|category|amount|type.");
            LocalDate date;
            double amount;
            try {
                date = LocalDate.parse(p[0].trim());
                amount = Double.parseDouble(p[2].trim());
            } catch (RuntimeException e) {
                throw new InvalidTransactionException("Invalid date or amount on expense line " + (i + 1) + ".");
            }
            String type = p[3].trim();
            if (!type.equals("essential") && !type.equals("optional")) {
                throw new InvalidTransactionException("Expense type must be essential or optional.");
            }
            checkDate(date);
            incoming[n++] = new Expense(String.format("T%04d", id++), date, amount, "", Transaction.FROM_WEBSITE,
                    p[1], type.equals("essential"));
        }
        // all valid: remove old website expenses, then add the new ones
        int i = 0;
        while (i < count) {
            if (transactions[i].getOrigin().equals(Transaction.FROM_WEBSITE)) removeTransaction(transactions[i].getId());
            else i++;
        }
        for (int k = 0; k < n; k++) add(incoming[k]);
        nextId = id;
        return n;
    }

    public synchronized int getTransactionCount() { return count; }

    public synchronized Transaction getTransaction(int i) {
        if (i < 0 || i >= count) throw new IndexOutOfBoundsException("No transaction at " + i);
        return transactions[i];
    }

    /** All expenses as Farihin's SpendingHistory, so the forecast learns from them. */
    public synchronized SpendingHistory toSpendingHistory() {
        SpendingHistory h = new SpendingHistory();
        for (int i = 0; i < count; i++) {
            if (transactions[i] instanceof Expense) {
                Expense e = (Expense) transactions[i];
                h.addRecord(e.getDate(), e.getCategory(), e.getAmount(), e.isEssential());
            }
        }
        return h;
    }

    // ---- totals used by reports ----

    public synchronized double totalIncome(LocalDate from, LocalDate to) {
        return total(from, to, true);
    }

    public synchronized double totalExpenses(LocalDate from, LocalDate to) {
        return total(from, to, false);
    }

    private double total(LocalDate from, LocalDate to, boolean income) {
        double sum = 0;
        for (int i = 0; i < count; i++) {
            Transaction t = transactions[i];
            if (t.getDate().isBefore(from) || t.getDate().isAfter(to)) continue;
            if ((t.getBalanceImpact() > 0) == income) sum += t.getAmount();
        }
        return sum;
    }

    /** Expense totals per category between two dates: names[k] spent totals[k]. Returns how many categories. */
    public synchronized int categoryTotals(LocalDate from, LocalDate to, String[] names, double[] totals) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            if (!(transactions[i] instanceof Expense)) continue;
            Expense e = (Expense) transactions[i];
            if (e.getDate().isBefore(from) || e.getDate().isAfter(to)) continue;
            int idx = -1;
            for (int k = 0; k < n; k++) if (names[k].equalsIgnoreCase(e.getCategory())) idx = k;
            if (idx == -1) {
                if (n == names.length) continue;
                names[n] = e.getCategory();
                idx = n++;
            }
            totals[idx] += e.getAmount();
        }
        return n;
    }

    // ============================================================ savings goals

    public synchronized int getGoalCount() { return goalCount; }

    public synchronized SavingsGoal getGoal(int i) {
        if (i < 0 || i >= goalCount) throw new IndexOutOfBoundsException("No goal at " + i);
        return goals[i];
    }

    public synchronized void addGoal(SavingsGoal goal) throws InvalidTransactionException {
        if (goalCount >= MAX_GOALS) throw new InvalidTransactionException("Too many savings goals (max " + MAX_GOALS + ").");
        goals[goalCount++] = goal;
    }

    /** Replaces all goals (website /api/goals). Lines: goal=name|target|saved */
    public synchronized void replaceGoals(String body) throws InvalidTransactionException {
        SavingsGoal[] fresh = new SavingsGoal[MAX_GOALS];
        int n = 0;
        String[] lines = body.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.isEmpty()) continue;
            if (!line.startsWith("goal=")) throw new InvalidTransactionException("Malformed goal line " + (i + 1) + ".");
            if (n >= MAX_GOALS) throw new InvalidTransactionException("Too many savings goals (max " + MAX_GOALS + ").");
            fresh[n++] = SavingsGoal.fromFileLine(line.substring(5));
        }
        goals = fresh;
        goalCount = n;
    }

    /** Moves spendable money into a goal: funds stay the same, protected savings go up. */
    public synchronized void contributeToGoal(int index, double amount) throws InvalidTransactionException {
        if (index < 0 || index >= goalCount) throw new InvalidTransactionException("No such savings goal.");
        if (!(amount > 0) || amount > Transaction.MAX_AMOUNT) throw new InvalidTransactionException("Contribution must be a positive amount.");
        if (amount > getUnreservedFunds()) throw new InvalidTransactionException("Not enough unreserved funds for this contribution.");
        goals[index].addToSaved(amount);
    }

    public synchronized void clearGoalsForLoad() {
        goals = new SavingsGoal[MAX_GOALS];
        goalCount = 0;
    }
}
