/**
 * HafsaModuleTest
 * Quick self-check for profile, income, expenses, arrays and validation.
 * Run: javac *.java && java HafsaModuleTest
 */
public class HafsaModuleTest {

    private static int passed = 0, failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "PASS " : "FAIL ") + name);
    }

    public static void main(String[] args) {
        FinanceManager fm = new FinanceManager();

        // Validation
        check("rejects blank nickname", fm.createProfile("", 1500, 0, 1200, 850, 0, 300) != null);
        check("rejects negative allowance", fm.createProfile("Ali", -1, 0, 1200, 850, 0, 300) != null);
        check("accepts valid profile", fm.createProfile("Ali", 1500, 0, 1500, 850, 850, 300) == null);
        check("valid date", Validator.isValidDate("2026-12-10"));
        check("invalid date Feb 30", !Validator.isValidDate("2026-02-30"));
        check("leap day 2028", Validator.isValidDate("2028-02-29"));
        check("bad category rejected", fm.addExpense("x", "Crypto", 10, "2026-12-01", false) == -1);

        // Income array
        int i1 = fm.addIncome("Allowance", 1500, "2026-12-01");
        check("income added", i1 == 1 && fm.getIncomeCount() == 1);
        check("delete income", fm.deleteIncome(i1) && fm.getIncomeCount() == 0);

        // Expense array: matches brief example (RM100 discretionary spent)
        fm.addExpense("Bubble tea", "Food", 40, "2026-12-02", false);
        int mid = fm.addExpense("Movie", "Entertainment", 60, "2026-12-03", false);
        fm.addExpense("Bus pass", "Transport", 50, "2026-12-04", true);
        check("3 expenses", fm.getExpenseCount() == 3);
        check("discretionary = 100", fm.getTotalDiscretionaryExpenses() == 100);
        check("search category Food", fm.searchByCategory("food").length == 1);
        check("search keyword 'bus'", fm.searchByKeyword("bus").length == 1);

        // Brief example: 1500 - 850 - 300 - 100 = 250
        check("planned budget = 250", fm.getPlannedDiscretionaryBudget() == 250);

        check("delete middle expense shifts array", fm.deleteExpense(mid) && fm.getExpenseCount() == 2
                && fm.getExpenses()[1].getDescription().equals("Bus pass"));

        // File round trip
        Expense e = Expense.fromFileString(fm.getExpenses()[0].toFileString());
        check("expense file round trip", e != null && e.getAmount() == 40);
        StudentProfile p = StudentProfile.fromFileString(fm.getProfile().toFileString());
        check("profile file round trip", p != null && p.getNickname().equals("Ali"));

        System.out.println("\n" + passed + " passed, " + failed + " failed");
    }
}
