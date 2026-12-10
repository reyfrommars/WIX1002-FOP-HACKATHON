import java.io.IOException;
import java.io.PrintStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

/**
 * Tests mixed Income/Expense save + reload and polymorphic dispatch, and that
 * InvalidTransactionException is thrown for bad data. Prints PASS/FAIL lines and saves
 * the output as evidence in reports/transaction_test_evidence.txt.
 *
 * Run from the project folder:  java src/TransactionPersistenceTest.java   (JDK 22+)
 * Uses its own folder (test-data/) so your real data is never touched.
 */
public class TransactionPersistenceTest {
    private static int passed = 0, failed = 0;
    private static StringBuilder out = new StringBuilder();

    public static void main(String[] args) throws Exception {
        Path testFolder = Path.of("test-data");
        deleteFolder(testFolder);

        LocalDate today = LocalDate.now();
        LocalDate setup = today.minusDays(5);
        LocalDate lastMonth = today.minusMonths(1);

        print("=== 1. Build a mixed ledger ===");
        FinanceManager fm = new FinanceManager();
        fm.setProfile("name=Test Student\navailableFunds=1000\nessentialExpenses=300\npattern=late\n"
                + "estimate=200\ngoal=Laptop|1500|250\n", setup);
        Transaction t1 = fm.addIncome(today.minusDays(2), 500, "Allowance");
        Transaction t2 = fm.addExpense(today.minusDays(1), 12.5, "Food", false, "Nasi lemak");
        Transaction t3 = fm.addExpense(today, 300, "Rent", true, "December rent");
        Transaction t4 = fm.addExpense(lastMonth, 80, "Shopping", false, "History only");
        fm.replaceWebsiteExpenses("expense=" + today + "|Transport|7.40|optional\n");
        for (int i = 0; i < fm.getTransactionCount(); i++) print("  " + fm.getTransaction(i));

        double fundsBefore = fm.getCurrentFunds();
        check("current funds = 1000 + 500 - 12.50 - 300 - 7.40", near(fundsBefore, 1180.10));
        check("remaining essentials = 300 - 300 paid", near(fm.getRemainingEssentials(), 0));
        check("protected savings = 250", near(fm.getProtectedSavings(), 250));

        print("\n=== 2. Save to .txt and reload into a NEW FinanceManager ===");
        FileManager files = new FileManager(testFolder.toString());
        files.saveAll(fm);
        print("transactions.txt:");
        for (String line : Files.readAllLines(testFolder.resolve("transactions.txt"))) print("  " + line);

        FinanceManager reloaded = new FinanceManager();
        String warnings = files.loadAll(reloaded);
        check("reload had no warnings", warnings.isEmpty());
        check("same number of transactions", reloaded.getTransactionCount() == fm.getTransactionCount());

        boolean sameTypes = true, sameIds = true, sameDates = true, sameAmounts = true;
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            Transaction a = fm.getTransaction(i), b = reloaded.getTransaction(i);
            if (a.getClass() != b.getClass()) sameTypes = false;
            if (!a.getId().equals(b.getId())) sameIds = false;
            if (!a.getDate().equals(b.getDate())) sameDates = false;
            if (!near(a.getAmount(), b.getAmount())) sameAmounts = false;
        }
        check("subclasses preserved (Income stays Income, Expense stays Expense)", sameTypes);
        check("IDs preserved", sameIds);
        check("dates preserved", sameDates);
        check("amounts preserved", sameAmounts);
        check("reloaded T0001 is an Income", reloaded.getTransaction(0) instanceof Income);
        check("reloaded T0003 is an essential Expense",
                reloaded.getTransaction(2) instanceof Expense && ((Expense) reloaded.getTransaction(2)).isEssential());
        check("website origin preserved", reloaded.getTransaction(4).getOrigin().equals(Transaction.FROM_WEBSITE));
        check("balance identical after reload", near(reloaded.getCurrentFunds(), fundsBefore));
        check("goals reloaded", reloaded.getGoalCount() == 1 && reloaded.getGoal(0).getName().equals("Laptop"));
        check("setup date reloaded", setup.equals(reloaded.getSetupDate()));

        Transaction next = reloaded.addIncome(today, 10, "Gift");
        check("new ID continues after reload (T0006)", next.getId().equals("T0006"));

        print("\n=== 3. Runtime dispatch through a Transaction[] array ===");
        Transaction[] mixed = {t1, t2, t3, t4};
        double sum = 0;
        for (Transaction t : mixed) {
            print(String.format("  %-8s %s getBalanceImpact() = %+.2f", t.getClass().getSimpleName(), t.getId(), t.getBalanceImpact()));
            sum += t.getBalanceImpact();
        }
        check("Income is +, Expense is - (sum = 500 - 12.50 - 300 - 80 = 107.50)", near(sum, 107.50));

        print("\n=== 4. InvalidTransactionException ===");
        expectInvalid("negative amount", () -> fm.addExpense(today, -5, "Food", false, ""));
        expectInvalid("zero amount", () -> fm.addIncome(today, 0, "Nothing"));
        expectInvalid("future date", () -> fm.addIncome(today.plusDays(3), 50, "Future"));
        expectInvalid("corrupt file line", () -> Transaction.fromFileLine("EXPENSE|T0009|not-a-date|5|x|APP|Food|false"));
        expectInvalid("unknown type in file", () -> Transaction.fromFileLine("TRANSFER|T0009|2026-01-01|5|x|APP"));
        expectInvalid("bad website expense", () -> fm.replaceWebsiteExpenses("expense=2026-01-01|Food|abc|optional"));
        check("bad website sync changed nothing", fm.getTransactionCount() == 5);

        print("\n=== 5. Corrupt line in file is skipped, the rest still loads ===");
        Files.writeString(testFolder.resolve("transactions.txt"),
                Files.readString(testFolder.resolve("transactions.txt")) + "GARBAGE LINE\n");
        FinanceManager partial = new FinanceManager();
        String w = files.loadAll(partial);
        print("  warning: " + w.trim());
        check("5 good transactions loaded, bad line reported", partial.getTransactionCount() == 5 && w.contains("skipped"));

        print("\n=== 6. Assessment uses reloaded data (Hafsa -> Farihin) ===");
        IntelligenceService intel = new IntelligenceService();
        intel.loadProfile(reloaded.getProfileText(), reloaded.getSetupDate());
        intel.useFinancialPosition(reloaded);
        intel.useHistory(reloaded.toSpendingHistory());
        AffordabilityCalculator.Result r = intel.assess(200, today);
        print(r.toDisplayString());
        check("unreserved funds come from FinanceManager", near(r.getUnreservedFunds(), reloaded.getUnreservedFunds()));

        print(String.format("%nRESULT: %d passed, %d failed", passed, failed));
        deleteFolder(testFolder);
        Files.createDirectories(Path.of("reports"));
        Files.writeString(Path.of("reports", "transaction_test_evidence.txt"),
                "Run on " + java.time.LocalDateTime.now() + System.lineSeparator() + out, StandardCharsets.UTF_8);
        System.out.println("Evidence saved to reports/transaction_test_evidence.txt");
        if (failed > 0) System.exit(1);
    }

    private interface Risky { void run() throws InvalidTransactionException; }

    private static void expectInvalid(String name, Risky r) {
        try {
            r.run();
            check(name + " -> should throw", false);
        } catch (InvalidTransactionException e) {
            check(name + " -> InvalidTransactionException: \"" + e.getMessage() + "\"", true);
        }
    }

    private static boolean near(double a, double b) { return Math.abs(a - b) < 0.005; }

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        print((ok ? "PASS  " : "FAIL  ") + name);
    }

    private static void print(String s) {
        System.out.println(s);
        out.append(s).append(System.lineSeparator());
    }

    private static void deleteFolder(Path p) throws IOException {
        if (!Files.exists(p)) return;
        try (var files = Files.list(p)) {
            for (Path f : (Iterable<Path>) files::iterator) Files.delete(f);
        }
        Files.delete(p);
    }
}
