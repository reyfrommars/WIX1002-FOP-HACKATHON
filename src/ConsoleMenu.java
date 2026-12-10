import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scanner-based console menu. Uses the same CentsibleApp (and the same data/*.txt files)
 * as the website, so both interfaces always show the same numbers.
 *
 * InvalidTransactionException is caught here and printed as a readable "Error: ..." line,
 * so a typo never crashes the program.
 */
public class ConsoleMenu {
    private final CentsibleApp app;
    private final Scanner in;
    private boolean serverRunning = false;

    public ConsoleMenu(CentsibleApp app, Scanner in) {
        this.app = app;
        this.in = in;
    }

    public void run() {
        System.out.println("==============================================");
        System.out.println("  CentsibleSpends - Know before you spend");
        System.out.println("==============================================");
        if (!app.isReady()) System.out.println("No profile yet. Choose 2 to set up your finances first.");
        else System.out.println("Welcome back, " + nameOrStudent() + "! Your saved data was reloaded.");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Choose an option: ", 0, 14);
            System.out.println();
            try {
                switch (choice) {
                    case 1:  showSummary(); break;
                    case 2:  setUpProfile(); break;
                    case 3:  addIncome(); break;
                    case 4:  addExpense(); break;
                    case 5:  listTransactions(); break;
                    case 6:  deleteTransaction(); break;
                    case 7:  manageGoals(); break;
                    case 8:  assessPurchase(); break;
                    case 9:  showForecast(); break;
                    case 10: generateReport(); break;
                    case 11: askIlmu(); break;
                    case 12: assessScreenshot(); break;
                    case 13: startServer(); break;
                    case 14: searchExpenses(); break;
                    case 0:  running = false; break;
                    default: System.out.println("Unknown option.");
                }
            } catch (InvalidTransactionException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IllegalStateException | IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (IOException e) {
                System.out.println("Error: could not save or read a file (" + e.getMessage() + ").");
            }
        }
        System.out.println("Goodbye! Your data is saved in the data folder.");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("----------------- MAIN MENU -----------------");
        System.out.println(" 1. View financial summary");
        System.out.println(" 2. Set up / update financial profile");
        System.out.println(" 3. Add income");
        System.out.println(" 4. Add expense");
        System.out.println(" 5. List transactions");
        System.out.println(" 6. Delete a transaction");
        System.out.println(" 7. Savings goals");
        System.out.println(" 8. Assess a purchase (score + ILMU explanation)");
        System.out.println(" 9. Month-end forecast and warning");
        System.out.println("10. Generate monthly report");
        System.out.println("11. Ask ILMU a money question");
        System.out.println("12. Assess a checkout screenshot (ILMU Vision, stretch)");
        System.out.println("13. Start website server (" + (serverRunning ? "running" : "stopped") + ")");
        System.out.println("14. Search & sort expenses");
        System.out.println(" 0. Exit");
    }

    // ============================================================ options

    private void showSummary() {
        FinanceManager fm = app.getFinance();
        requireProfile();
        System.out.println("Student             : " + nameOrStudent());
        System.out.println("Set up on           : " + fm.getSetupDate());
        System.out.printf("Starting funds      : RM%.2f%n", fm.getStartingFunds());
        System.out.printf("Current funds       : RM%.2f%n", fm.getCurrentFunds());
        System.out.printf("Protected savings   : RM%.2f%n", fm.getProtectedSavings());
        System.out.printf("Essentials remaining: RM%.2f%n", fm.getRemainingEssentials());
        System.out.printf("Unreserved funds    : RM%.2f%n", fm.getUnreservedFunds());
        System.out.println("Transactions        : " + fm.getTransactionCount());
        System.out.println("Savings goals       : " + fm.getGoalCount());
    }

    private void setUpProfile() throws IOException {
        System.out.println("Profile setup (this replaces your current profile; transactions are kept).");
        String name = readValid("Your name: ", "name");
        double funds = readMoney("Money you have right now (RM): ");
        double essentials = readMoney("Essential expenses still to pay this month, e.g. rent, bills (RM): ");
        System.out.println("When do you usually spend the most? 1) early  2) middle  3) late  4) evenly  5) not sure");
        int p = readInt("Choice: ", 1, 5);
        String[] patterns = {"early", "middle", "late", "even", "unsure"};
        String estimate = readLine("Other spending expected for the rest of this month (RM, blank if unsure): ");

        StringBuilder body = new StringBuilder();
        body.append("name=").append(name.replace("\n", " ")).append("\n");
        body.append("availableFunds=").append(funds).append("\n");
        body.append("essentialExpenses=").append(essentials).append("\n");
        body.append("pattern=").append(patterns[p - 1]).append("\n");
        if (!estimate.isEmpty()) body.append("estimate=").append(estimate).append("\n");
        // keep existing goals
        FinanceManager fm = app.getFinance();
        for (int i = 0; i < fm.getGoalCount(); i++) body.append("goal=").append(fm.getGoal(i).toFileLine()).append("\n");
        app.saveProfile(body.toString());
        System.out.println("Profile saved.");
    }

    private void addIncome() throws InvalidTransactionException, IOException {
        double amount = readMoney("Amount received (RM): ");
        String source = readValid("Source (e.g. Allowance, PTPTN, Part-time): ", "text");
        LocalDate date = readDate();
        Transaction t = app.addIncome(date, amount, source);
        System.out.println("Saved " + t.getId() + ": " + t);
    }

    private void addExpense() throws InvalidTransactionException, IOException {
        double amount = readMoney("Amount spent (RM): ");
        String category = Validator.toTitleCase(readValid("Category (e.g. Food, Transport, Shopping): ", "category"));
        boolean essential = readValid("Is it essential (rent, bills, fees)? (y/n): ", "yesno").toLowerCase().startsWith("y");
        String description = readValid("Description (optional): ", "optional");
        LocalDate date = readDate();
        Transaction t = app.addExpense(date, amount, category, essential, description);
        System.out.println("Saved " + t.getId() + ": " + t);
    }

    private void listTransactions() {
        FinanceManager fm = app.getFinance();
        if (fm.getTransactionCount() == 0) {
            System.out.println("No transactions yet.");
            return;
        }
        System.out.println("ID     Date       Type    Details                       Impact (RM)");
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            System.out.println(fm.getTransaction(i));     // toString() is polymorphic via getLabel()
        }
    }

    private void deleteTransaction() throws IOException {
        listTransactions();
        String id = readLine("ID to delete (blank to cancel): ");
        if (id.isEmpty()) return;
        System.out.println(app.removeTransaction(id) ? "Deleted " + id + "." : "No transaction with ID " + id + ".");
    }

    private void manageGoals() throws InvalidTransactionException, IOException {
        FinanceManager fm = app.getFinance();
        if (fm.getGoalCount() == 0) System.out.println("No savings goals yet.");
        for (int i = 0; i < fm.getGoalCount(); i++) System.out.println((i + 1) + ". " + fm.getGoal(i));
        System.out.println("a) add goal   c) contribute to goal   (blank) back");
        String c = readLine("Choice: ").toLowerCase();
        if (c.equals("a")) {
            String name = readLine("Goal name: ");
            double target = readMoney("Target amount (RM): ");
            double saved = readMoney("Already saved (RM): ");
            app.addGoal(name, target, saved);
            System.out.println("Goal added.");
        } else if (c.equals("c") && fm.getGoalCount() > 0) {
            int g = readInt("Goal number: ", 1, fm.getGoalCount());
            double amount = readMoney("Amount to move into this goal (RM): ");
            app.contributeToGoal(g - 1, amount);
            System.out.println("Done: " + fm.getGoal(g - 1));
        }
    }

    private void assessPurchase() {
        requireProfile();
        double price = readMoney("Purchase price (RM): ");
        if (price <= 0) throw new IllegalArgumentException("Price must be greater than zero.");
        showAssessment(price);
    }

    private void showAssessment(double price) {
        AffordabilityCalculator.Result r = app.assess(price);
        System.out.println(r.toDisplayString());
        System.out.println();
        System.out.println("Asking ILMU for an explanation...");
        String ai = app.getAI().explainPurchase(r);
        System.out.println(ai != null ? "ILMU: " + ai
                : "AI explanation unavailable (" + app.getAI().getLastError() + "). The Java assessment above is still valid.");
    }

    private void showForecast() {
        requireProfile();
        String facts = app.getIntelligence().outlookSummary(LocalDate.now());
        System.out.println(facts.replace(". ", ".\n"));
        String ai = app.getAI().explainOutlook(facts);
        System.out.println();
        System.out.println(ai != null ? "ILMU: " + ai : "AI explanation unavailable (" + app.getAI().getLastError() + ").");
    }

    private void generateReport() throws IOException {
        String m = readLine("Month (YYYY-MM, blank for this month): ");
        YearMonth ym;
        try {
            ym = m.isEmpty() ? YearMonth.now() : YearMonth.parse(m);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Month must look like 2026-12.");
        }
        System.out.println(app.report(ym.getYear(), ym.getMonthValue()));
        System.out.println("Saved to reports/report_" + ym + ".txt");
    }

    private void askIlmu() {
        String q = readLine("Your question: ");
        if (q.isEmpty()) return;
        String context = app.isReady() ? " (Context: " + app.getIntelligence().outlookSummary(LocalDate.now()) + ")" : "";
        String ai = app.getAI().ask(q + context);
        System.out.println(ai != null ? "ILMU: " + ai : "AI unavailable: " + app.getAI().getLastError());
    }

    /** STRETCH: ILMU Vision reads the total from a checkout screenshot, then Java assesses it. */
    private void assessScreenshot() {
        requireProfile();
        String file = readLine("Path to checkout screenshot (.png/.jpg): ").replace("\"", "");
        Path path = Path.of(file);
        if (!Files.isRegularFile(path)) throw new IllegalArgumentException("File not found: " + file);
        System.out.println("Sending screenshot to ILMU Vision...");
        String reply = app.getAI().askWithImage(
            "This is a screenshot of an online checkout page. What is the final total amount to pay? "
          + "Reply with only the number in Malaysian Ringgit, e.g. 199.90. If there is no total, reply NONE.", path);
        if (reply == null) {
            System.out.println("ILMU Vision unavailable: " + app.getAI().getLastError());
            return;
        }
        Matcher m = Pattern.compile("(\\d{1,3}(,\\d{3})+|\\d+)(\\.\\d{1,2})?").matcher(reply);
        if (!m.find()) {
            System.out.println("ILMU could not find a total in the screenshot (reply: " + reply + ").");
            return;
        }
        double price = Double.parseDouble(m.group().replace(",", ""));
        System.out.printf("ILMU recognised a checkout total of RM%.2f.%n", price);
        if (!readLine("Is this correct? (y/n): ").toLowerCase().startsWith("y")) {
            price = readMoney("Enter the correct total (RM): ");
        }
        if (price <= 0) throw new IllegalArgumentException("Price must be greater than zero.");
        showAssessment(price);
    }

    private void startServer() {
        if (serverRunning) {
            System.out.println("Server already running at http://localhost:8080/");
            return;
        }
        try {
            WebServer.start(app);
            serverRunning = true;
            System.out.println("Website running at http://localhost:8080/ (stops when you exit the menu).");
        } catch (IOException e) {
            System.out.println("Error: could not start the server (is port 8080 already in use?).");
        }
    }

    // ============================================================ input helpers

    // ============================================== search & sort (Hafsa)

    private void searchExpenses() {
        FinanceManager fm = app.getFinance();
        if (ExpenseSearch.allExpenses(fm).length == 0) {
            System.out.println("No expenses recorded yet.");
            return;
        }
        System.out.println("1. Search by category");
        System.out.println("2. Search by keyword");
        System.out.println("3. Top 5 largest expenses");
        System.out.println("4. Essential vs optional spending");
        int c = readInt("Choose: ", 1, 4);
        Expense[] result;
        if (c == 1) {
            result = ExpenseSearch.searchByCategory(fm, readValid("Category: ", "category"));
        } else if (c == 2) {
            result = ExpenseSearch.searchByKeyword(fm, readValid("Keyword: ", "text"));
        } else if (c == 3) {
            result = ExpenseSearch.topExpenses(fm, 5);
        } else {
            double[] t = ExpenseSearch.essentialVsOptional(fm);
            double sum = t[0] + t[1];
            System.out.printf("Essential: RM%.2f (%.0f%%)%n", t[0], sum == 0 ? 0 : t[0] * 100 / sum);
            System.out.printf("Optional : RM%.2f (%.0f%%)%n", t[1], sum == 0 ? 0 : t[1] * 100 / sum);
            return;
        }
        if (result.length == 0) {
            System.out.println("No matching expenses.");
            return;
        }
        for (int i = 0; i < result.length; i++) System.out.println(result[i]);
        System.out.printf("%d expense(s), total RM%.2f%n", result.length, ExpenseSearch.total(result));
    }

    /** Keeps asking until the input passes the matching Validator check. */
    private String readValid(String prompt, String kind) {
        while (true) {
            String s = readLine(prompt);
            boolean ok;
            String hint;
            if (kind.equals("name")) {
                ok = Validator.isValidName(s);
                hint = "Use 1-40 letters (spaces, ' . - allowed).";
            } else if (kind.equals("category")) {
                ok = Validator.isValidCategory(s);
                hint = "Use 1-30 letters/digits (spaces, & - allowed).";
            } else if (kind.equals("yesno")) {
                ok = Validator.isYesNo(s);
                hint = "Please type y or n.";
            } else if (kind.equals("optional")) {
                ok = Validator.isValidOptionalText(s);
                hint = "Max 100 characters and no '|'.";
            } else {
                ok = Validator.isValidRequiredText(s);
                hint = "This cannot be blank (max 100 characters, no '|').";
            }
            if (ok) return s;
            System.out.println(hint);
        }
    }

    private void requireProfile() {
        if (!app.isReady()) throw new IllegalStateException("Set up your profile first (option 2).");
    }

    private String nameOrStudent() {
        String n = app.getFinance().getStudentName();
        return n == null || n.isEmpty() ? "student" : n;
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!in.hasNextLine()) {           // input closed (e.g. Ctrl+D): exit cleanly
            System.out.println();
            System.exit(0);
        }
        return in.nextLine().trim();
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            String s = readLine(prompt);
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException e) {
                // fall through
            }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private double readMoney(String prompt) {
        while (true) {
            String s = readLine(prompt).replace("RM", "").replace("rm", "").replace(",", "").trim();
            try {
                double v = Double.parseDouble(s);
                if (v >= 0 && v <= Transaction.MAX_AMOUNT && !Double.isNaN(v)) return v;
            } catch (NumberFormatException e) {
                // fall through
            }
            System.out.println("Please enter a valid amount, e.g. 12.50.");
        }
    }

    private LocalDate readDate() {
        while (true) {
            String s = readLine("Date (YYYY-MM-DD, blank for today): ");
            if (s.isEmpty()) return LocalDate.now();
            try {
                return LocalDate.parse(s);
            } catch (DateTimeException e) {
                System.out.println("Please use the format 2026-12-10.");
            }
        }
    }
}
