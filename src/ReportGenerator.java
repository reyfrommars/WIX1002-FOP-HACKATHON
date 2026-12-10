import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;

/** Builds a monthly financial report and saves it as reports/report_YYYY-MM.txt. */
public class ReportGenerator {
    private final Path folder;

    public ReportGenerator(String folderName) {
        folder = Path.of(folderName);
    }

    public String generate(CentsibleApp app, int year, int month) throws IOException {
        FinanceManager fm = app.getFinance();
        YearMonth ym = YearMonth.of(year, month);
        LocalDate from = ym.atDay(1);
        LocalDate to = ym.atEndOfMonth();
        String nl = System.lineSeparator();
        StringBuilder r = new StringBuilder();

        r.append("==============================================").append(nl);
        r.append(" CentsibleSpends Financial Report - ").append(ym).append(nl);
        r.append(" Generated: ").append(LocalDate.now()).append(nl);
        if (fm.hasProfile()) r.append(" Student: ").append(fm.getStudentName()).append(nl);
        r.append("==============================================").append(nl).append(nl);

        double income = fm.totalIncome(from, to);
        double spent = fm.totalExpenses(from, to);
        r.append(String.format("Total income      : RM%10.2f%n", income));
        r.append(String.format("Total expenses    : RM%10.2f%n", spent));
        r.append(String.format("Net for the month : RM%10.2f%n", income - spent)).append(nl);

        // category breakdown
        String[] names = new String[50];
        double[] totals = new double[50];
        int n = fm.categoryTotals(from, to, names, totals);
        r.append("Spending by category:").append(nl);
        if (n == 0) r.append("  (no expenses recorded)").append(nl);
        for (int i = 0; i < n; i++) {
            double pct = spent > 0 ? totals[i] / spent * 100 : 0;
            r.append(String.format("  %-18s RM%10.2f  %5.1f%%  %s%n", names[i], totals[i], pct, bar(pct)));
        }
        r.append(nl);

        // essential vs optional
        double essential = 0;
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            Transaction t = fm.getTransaction(i);
            if (t instanceof Expense && ((Expense) t).isEssential()
                    && !t.getDate().isBefore(from) && !t.getDate().isAfter(to)) essential += t.getAmount();
        }
        r.append(String.format("Essential spending: RM%10.2f%n", essential));
        r.append(String.format("Optional spending : RM%10.2f%n", spent - essential)).append(nl);

        // goals
        r.append("Savings goals:").append(nl);
        if (fm.getGoalCount() == 0) r.append("  (none)").append(nl);
        for (int i = 0; i < fm.getGoalCount(); i++) r.append("  ").append(fm.getGoal(i)).append(nl);
        r.append(nl);

        // current position and outlook
        if (fm.hasProfile()) {
            r.append(String.format("Current funds       : RM%10.2f%n", fm.getCurrentFunds()));
            r.append(String.format("Protected savings   : RM%10.2f%n", fm.getProtectedSavings()));
            r.append(String.format("Essentials remaining: RM%10.2f%n", fm.getRemainingEssentials()));
            r.append(String.format("Unreserved funds    : RM%10.2f%n", fm.getUnreservedFunds())).append(nl);
            r.append("Outlook: ").append(app.getIntelligence().outlookSummary(LocalDate.now())).append(nl).append(nl);
        }

        // transactions
        r.append("Transactions:").append(nl);
        int shown = 0;
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            Transaction t = fm.getTransaction(i);
            if (t.getDate().isBefore(from) || t.getDate().isAfter(to)) continue;
            r.append("  ").append(t).append(nl);
            shown++;
        }
        if (shown == 0) r.append("  (none)").append(nl);

        String text = r.toString();
        Files.createDirectories(folder);
        Files.writeString(folder.resolve("report_" + ym + ".txt"), text, StandardCharsets.UTF_8);
        return text;
    }

    private static String bar(double pct) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < (int) Math.round(pct / 5); i++) b.append('#');
        return b.toString();
    }

    public Path getFolder() { return folder; }
}
