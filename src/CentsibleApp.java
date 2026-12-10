import java.io.IOException;
import java.time.LocalDate;

/**
 * Glue between the three parts of the backend, shared by the website API and the console menu:
 *   FinanceManager (Hafsa: money, goals, transactions)
 *   IntelligenceService (Farihin: forecast, score)
 *   FileManager + AIHelper + ReportGenerator (Kefin: files, ILMU, reports)
 *
 * Every change is saved to the .txt files straight away, and the intelligence layer is
 * refreshed so the next forecast/score uses the newest data.
 */
public class CentsibleApp {
    private final FinanceManager finance = new FinanceManager();
    private final IntelligenceService intelligence = new IntelligenceService();
    private final FileManager files;
    private final AIHelper ai;
    private final ReportGenerator reports;

    public CentsibleApp(String dataFolder, String reportsFolder, String configFile, String aiLogFile) {
        files = new FileManager(dataFolder);
        ai = new AIHelper(configFile, aiLogFile);
        reports = new ReportGenerator(reportsFolder);
        intelligence.useFinancialPosition(finance);     // Hafsa's class feeds Farihin's
    }

    public FinanceManager getFinance()           { return finance; }
    public IntelligenceService getIntelligence() { return intelligence; }
    public AIHelper getAI()                      { return ai; }

    /** Reload financial information on startup. Returns warnings (empty if none). */
    public synchronized String load() {
        String warnings;
        try {
            warnings = files.loadAll(finance);
        } catch (IOException e) {
            warnings = "Could not read saved data: " + e.getMessage();
        }
        refreshIntelligence();
        return warnings;
    }

    /** Pushes the latest profile and expense history into Farihin's IntelligenceService. */
    private void refreshIntelligence() {
        if (finance.hasProfile()) intelligence.loadProfile(finance.getProfileText(), finance.getSetupDate());
        intelligence.useHistory(finance.toSpendingHistory());
    }

    private void saveAndRefresh() throws IOException {
        refreshIntelligence();
        files.saveAll(finance);
    }

    // ============================================================ changes

    public synchronized void saveProfile(String body) throws IOException {
        finance.setProfile(body, LocalDate.now());
        saveAndRefresh();
    }

    public synchronized int syncWebsiteExpenses(String body) throws InvalidTransactionException, IOException {
        int n = finance.replaceWebsiteExpenses(body);
        saveAndRefresh();
        return n;
    }

    public synchronized Transaction addIncome(LocalDate date, double amount, String source)
            throws InvalidTransactionException, IOException {
        Transaction t = finance.addIncome(date, amount, source);
        saveAndRefresh();
        return t;
    }

    public synchronized Transaction addExpense(LocalDate date, double amount, String category, boolean essential,
                                               String description) throws InvalidTransactionException, IOException {
        Transaction t = finance.addExpense(date, amount, category, essential, description);
        saveAndRefresh();
        return t;
    }

    public synchronized boolean removeTransaction(String id) throws IOException {
        boolean removed = finance.removeTransaction(id);
        if (removed) saveAndRefresh();
        return removed;
    }

    public synchronized void replaceGoals(String body) throws InvalidTransactionException, IOException {
        finance.replaceGoals(body);
        saveAndRefresh();
    }

    public synchronized void addGoal(String name, double target, double saved) throws InvalidTransactionException, IOException {
        finance.addGoal(new SavingsGoal(name, target, saved));
        saveAndRefresh();
    }

    public synchronized void contributeToGoal(int index, double amount) throws InvalidTransactionException, IOException {
        finance.contributeToGoal(index, amount);
        saveAndRefresh();
    }

    // ============================================================ results

    public synchronized boolean isReady() { return finance.hasProfile(); }

    public synchronized AffordabilityCalculator.Result assess(double price) {
        return intelligence.assess(price, LocalDate.now());
    }

    public synchronized String report(int year, int month) throws IOException {
        return reports.generate(this, year, month);
    }
}
