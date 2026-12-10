import java.util.Scanner;

/**
 * ProfileMenu
 * Scanner sub-menu for profile, income and expense management.
 * ConsoleMenu (Aimin) can call: new ProfileMenu(financeManager, scanner).show();
 * Owner: Hafsa Zahid
 */
public class ProfileMenu {

    private FinanceManager fm;
    private Scanner sc;
    private String today;

    public ProfileMenu(FinanceManager fm, Scanner sc) {
        this.fm = fm;
        this.sc = sc;
        this.today = java.time.LocalDate.now().toString();
    }

    public void show() {
        int choice;
        do {
            System.out.println("\n===== Profile, Income & Expenses =====");
            System.out.println("1. Quick Setup (create / replace profile)");
            System.out.println("2. View profile & budget");
            System.out.println("3. Add income");
            System.out.println("4. List income");
            System.out.println("5. Delete income");
            System.out.println("6. Add expense");
            System.out.println("7. List expenses");
            System.out.println("8. Search expenses (category / keyword)");
            System.out.println("9. Delete expense");
            System.out.println("10. Spending by category");
            System.out.println("0. Back");
            choice = Validator.readInt(sc, "Choose: ", 0, 10);

            switch (choice) {
                case 1: quickSetup(); break;
                case 2: viewProfile(); break;
                case 3: addIncome(); break;
                case 4: listIncome(); break;
                case 5: deleteIncome(); break;
                case 6: addExpense(); break;
                case 7: listExpenses(); break;
                case 8: searchExpenses(); break;
                case 9: deleteExpense(); break;
                case 10: categoryBreakdown(); break;
                default: break;
            }
        } while (choice != 0);
    }

    private void quickSetup() {
        System.out.println("\n--- Quick Setup (no documents needed) ---");
        String name;
        while (true) {
            System.out.print("Nickname: ");
            name = sc.nextLine().trim();
            if (Validator.isValidNickname(name)) break;
            System.out.println("  Nickname must be 1-30 characters with no '|'.");
        }
        double allowance = Validator.readAmount(sc, "Monthly allowance (RM): ", true);
        double partTime = Validator.readAmount(sc, "Part-time income per month (RM, 0 if none): ", true);
        double funds = Validator.readAmount(sc, "Current available funds (RM): ", true);
        double living = Validator.readAmount(sc, "Estimated monthly living costs (RM): ", true);
        double unpaid = Validator.readAmount(sc, "Unpaid essentials this month (RM): ", true);
        double savings = Validator.readAmount(sc, "Protected savings this month (RM): ", true);

        String err = fm.createProfile(name, allowance, partTime, funds, living, unpaid, savings);
        if (err == null) System.out.println("Profile saved for " + name + ".");
        else System.out.println("Error: " + err);
    }

    private void viewProfile() {
        if (!fm.hasProfile()) {
            System.out.println("No profile yet. Use Quick Setup first.");
            return;
        }
        System.out.println("\n" + fm.getProfile());
        System.out.printf("Recorded income: RM %.2f%n", fm.getTotalIncome());
        System.out.printf("Essential spending: RM %.2f%n", fm.getTotalEssentialExpenses());
        System.out.printf("Discretionary spending: RM %.2f%n", fm.getTotalDiscretionaryExpenses());
        System.out.printf("Available discretionary budget: RM %.2f%n", fm.getAvailableDiscretionaryBudget());
    }

    private void addIncome() {
        String src = Validator.readText(sc, "Source (e.g. Allowance, Part-time): ");
        double amt = Validator.readAmount(sc, "Amount (RM): ", false);
        String date = Validator.readDate(sc, "Date YYYY-MM-DD", today);
        int id = fm.addIncome(src, amt, date);
        System.out.println(id == -1 ? "Could not add income (invalid or storage full)." : "Income added with ID " + id + ".");
    }

    private void listIncome() {
        if (fm.getIncomeCount() == 0) { System.out.println("No income recorded."); return; }
        Income[] arr = fm.getIncomes();
        for (int i = 0; i < fm.getIncomeCount(); i++) System.out.println(arr[i]);
        System.out.printf("Total: RM %.2f%n", fm.getTotalIncome());
    }

    private void deleteIncome() {
        listIncome();
        if (fm.getIncomeCount() == 0) return;
        int id = Validator.readInt(sc, "Income ID to delete: ", 1, Integer.MAX_VALUE);
        System.out.println(fm.deleteIncome(id) ? "Deleted." : "ID not found.");
    }

    private void addExpense() {
        String desc = Validator.readText(sc, "Description: ");
        System.out.println("Categories:");
        for (int i = 0; i < Expense.CATEGORIES.length; i++) {
            System.out.println("  " + (i + 1) + ". " + Expense.CATEGORIES[i]);
        }
        int c = Validator.readInt(sc, "Category number: ", 1, Expense.CATEGORIES.length);
        double amt = Validator.readAmount(sc, "Amount (RM): ", false);
        String date = Validator.readDate(sc, "Date YYYY-MM-DD", today);
        boolean essential = Validator.readYesNo(sc, "Is this an essential expense?");
        int id = fm.addExpense(desc, Expense.CATEGORIES[c - 1], amt, date, essential);
        System.out.println(id == -1 ? "Could not add expense (invalid or storage full)." : "Expense added with ID " + id + ".");
    }

    private void listExpenses() {
        if (fm.getExpenseCount() == 0) { System.out.println("No expenses recorded."); return; }
        Expense[] arr = fm.getExpenses();
        for (int i = 0; i < fm.getExpenseCount(); i++) System.out.println(arr[i]);
        System.out.printf("Total: RM %.2f%n", fm.getTotalExpenses());
    }

    private void searchExpenses() {
        System.out.println("1. By category   2. By keyword");
        int mode = Validator.readInt(sc, "Choose: ", 1, 2);
        Expense[] result;
        if (mode == 1) {
            for (int i = 0; i < Expense.CATEGORIES.length; i++) {
                System.out.println("  " + (i + 1) + ". " + Expense.CATEGORIES[i]);
            }
            int c = Validator.readInt(sc, "Category number: ", 1, Expense.CATEGORIES.length);
            result = fm.searchByCategory(Expense.CATEGORIES[c - 1]);
        } else {
            String k = Validator.readText(sc, "Keyword: ");
            result = fm.searchByKeyword(k);
        }
        if (result.length == 0) System.out.println("No matches.");
        for (int i = 0; i < result.length; i++) System.out.println(result[i]);
    }

    private void deleteExpense() {
        listExpenses();
        if (fm.getExpenseCount() == 0) return;
        int id = Validator.readInt(sc, "Expense ID to delete: ", 1, Integer.MAX_VALUE);
        System.out.println(fm.deleteExpense(id) ? "Deleted." : "ID not found.");
    }

    private void categoryBreakdown() {
        double[] totals = fm.getTotalsByCategory();
        System.out.println("\n--- Spending by category ---");
        for (int i = 0; i < totals.length; i++) {
            if (totals[i] > 0) System.out.printf("%-14s RM %.2f%n", Expense.CATEGORIES[i], totals[i]);
        }
    }
}
