import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Locale;

/**
 * All JSON endpoints used by the website, the Chrome extension and curl.
 * Request bodies are plain text "key=value" lines (same style as the website already uses).
 *
 *   GET  /api/profile                     current position + goals
 *   POST /api/profile                     save onboarding profile (website)
 *   POST /api/expenses                    website expense list (replaces previous website expenses)
 *   GET  /api/transactions                list all transactions
 *   POST /api/transactions                type=income|expense, amount=, date=, category=, essential=, source=, description=
 *   DELETE /api/transactions?id=T0001     remove one transaction
 *   GET  /api/goals | POST /api/goals     list / replace savings goals (goal=name|target|saved lines)
 *   GET  /api/dashboard                   Farihin's dashboard + projected balance, warning, ILMU explanation
 *   GET  /api/forecast                    month-end forecast and warning
 *   GET  /api/report?month=2026-12        generate reports/report_2026-12.txt
 *   POST /api/assess                      (in WebServer) score + ILMU explanation
 *
 * InvalidTransactionException and other bad input are caught here and returned as
 * {"message": "..."} with HTTP 400, so the program never crashes on bad data.
 */
public final class FinanceApi {
    private static final int MAX_BODY = 64 * 1024;

    private FinanceApi() { }

    private static String weeklySpendingFields(
            FinanceManager fm, LocalDate today) {

        double[] weekly = new double[4];
        int expenseCount = 0;
        YearMonth month = YearMonth.from(today);

        for (int i = 0; i < fm.getTransactionCount(); i++) {
            Transaction t = fm.getTransaction(i);

            if (t instanceof Expense
                    && YearMonth.from(t.getDate()).equals(month)
                    && !t.getDate().isAfter(today)) {

                int week = Math.min(3,
                    (t.getDate().getDayOfMonth() - 1) / 7);

                weekly[week] += t.getAmount();
                expenseCount++;
            }
        }

        return String.format(Locale.ROOT,
            "\"weeklySpending\":[%.2f,%.2f,%.2f,%.2f],"
            + "\"weeklyExpenseCount\":%d,"
            + "\"weeklyMonth\":\"%s\","
            + "\"weeklyElapsedWeeks\":%d",
            weekly[0], weekly[1], weekly[2], weekly[3],
            expenseCount, month,
            Math.min(4, (today.getDayOfMonth() - 1) / 7 + 1));
    }


    /** What an endpoint does. Any of these exceptions become a readable JSON error. */
    private interface Action {
        String run(HttpExchange exchange, String body) throws InvalidTransactionException, IOException;
    }

    public static void register(HttpServer server, CentsibleApp app) {

        server.createContext("/api/profile", ex -> handle(ex, "GET,POST", (e, body) -> {
            if (e.getRequestMethod().equals("POST")) {
                app.saveProfile(body);
                return "{\"status\":\"saved\"}";
            }
            return profileJson(app);
        }));

        server.createContext("/api/expenses", ex -> handle(ex, "POST", (e, body) -> {
            int n = app.syncWebsiteExpenses(body);
            return "{\"status\":\"saved\",\"count\":" + n + "}";
        }));

        server.createContext("/api/transactions", ex -> handle(ex, "GET,POST,DELETE", (e, body) -> {
            String method = e.getRequestMethod();
            if (method.equals("GET")) return transactionsJson(app.getFinance());
            if (method.equals("DELETE")) {
                String id = query(e, "id");
                if (id == null || !app.removeTransaction(id)) throw new InvalidTransactionException("No transaction with id " + id + ".");
                return "{\"status\":\"deleted\",\"id\":\"" + esc(id) + "\"}";
            }
            Transaction t = addFromText(app, body);
            return "{\"status\":\"saved\",\"transaction\":" + transactionJson(t) + "}";
        }));

        server.createContext("/api/goals", ex -> handle(ex, "GET,POST", (e, body) -> {
            if (e.getRequestMethod().equals("POST")) app.replaceGoals(body);
            return goalsJson(app.getFinance());
        }));

        server.createContext("/api/dashboard", ex -> handle(ex, "GET", (e, body) -> {
            LocalDate today = LocalDate.now();
            String base;
            String extra;
            String facts;
            synchronized (app) {
                base = app.getIntelligence().dashboardJson(today);
                extra = app.getIntelligence().outlookFields(today) + ", " + weeklySpendingFields(app.getFinance(), today);
                facts = app.getIntelligence().outlookSummary(today);
            }
            String json = base.substring(0, base.length() - 1) + ", " + extra;
            String ai = app.getAI().explainOutlook(facts);
            if (ai != null) json += ", \"aiExplanation\": \"" + esc(ai) + "\"";
            else json += ", \"aiStatus\": \"" + esc(app.getAI().getLastError()) + "\"";
            return json + "}";
        }));

        server.createContext("/api/forecast", ex -> handle(ex, "GET", (e, body) -> {
            synchronized (app) {
                return app.getIntelligence().forecastJson(LocalDate.now());
            }
        }));

        server.createContext("/api/report", ex -> handle(ex, "GET", (e, body) -> {
            String m = query(e, "month");
            YearMonth ym;
            try {
                ym = (m == null || m.isEmpty()) ? YearMonth.now() : YearMonth.parse(m);
            } catch (DateTimeException err) {
                throw new IllegalArgumentException("month must look like 2026-12.");
            }
            String text = app.report(ym.getYear(), ym.getMonthValue());
            return "{\"status\":\"saved\",\"file\":\"reports/report_" + ym + ".txt\",\"report\":\"" + esc(text) + "\"}";
        }));
    }

    /** Called from WebServer's /api/assess once the amount is validated. Adds the ILMU explanation. */
    public static String buildAssessResponse(CentsibleApp app, double price) {
        AffordabilityCalculator.Result result = null;
        String json;
        synchronized (app) {
            json = IntelligenceApi.buildAssessResponse(app.getIntelligence(), price);
            if (app.isReady()) result = app.assess(price);
        }
        if (result == null) return json;                    // "pending": no profile yet
        String ai = app.getAI().explainPurchase(result);     // outside the lock: may take a few seconds
        String extra = ai != null
                ? ", \"aiExplanation\": \"" + esc(ai) + "\""
                : ", \"aiStatus\": \"" + esc(app.getAI().getLastError()) + "\"";
        return json.substring(0, json.length() - 1) + extra + "}";
    }

    // ============================================================ request handling

    private static void handle(HttpExchange exchange, String methods, Action action) throws IOException {
        int status;
        String response;
        try {
            String method = exchange.getRequestMethod();
            if (!ApiSecurity.isAllowed(exchange)) {
                status = 403;
                response = "{\"message\":\"Forbidden.\"}";
            } else if (!("," + methods + ",").contains("," + method + ",")) {
                status = 405;
                response = "{\"message\":\"" + methods.replace(",", " or ") + " required.\"}";
            } else {
                String body = "";
                if (method.equals("POST")) {
                    byte[] raw = exchange.getRequestBody().readNBytes(MAX_BODY + 1);
                    if (raw.length > MAX_BODY) throw new IllegalArgumentException("Request too large.");
                    body = new String(raw, StandardCharsets.UTF_8);
                }
                response = action.run(exchange, body);
                status = 200;
            }
        } catch (InvalidTransactionException e) {
            status = 400;
            response = "{\"message\":\"" + esc(e.getMessage()) + "\"}";
        } catch (IllegalStateException e) {
            status = 409;
            response = "{\"message\":\"" + esc(e.getMessage()) + "\"}";
        } catch (IllegalArgumentException | DateTimeException e) {
            status = 400;
            response = "{\"message\":\"" + esc(String.valueOf(e.getMessage())) + "\"}";
        } catch (IOException e) {
            status = 500;
            response = "{\"message\":\"Could not save data to the data folder.\"}";
        } catch (RuntimeException e) {
            status = 500;
            response = "{\"message\":\"Unexpected server error.\"}";
        }
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String query(HttpExchange exchange, String key) {
        String q = exchange.getRequestURI().getRawQuery();
        if (q == null) return null;
        String[] pairs = q.split("&");
        for (String pair : pairs) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(key)) {
                return URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    /** Parses "key=value" lines and adds an Income or Expense. */
    private static Transaction addFromText(CentsibleApp app, String body) throws InvalidTransactionException, IOException {
        String type = "", amountText = "", dateText = "", category = "", source = "", description = "", essential = "false";
        String[] lines = body.split("\\r?\\n");
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty()) continue;
            int eq = line.indexOf('=');
            if (eq <= 0) throw new InvalidTransactionException("Each line must be key=value.");
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            switch (key) {
                case "type":        type = value.toLowerCase(); break;
                case "amount":      amountText = value; break;
                case "date":        dateText = value; break;
                case "category":    category = value; break;
                case "source":      source = value; break;
                case "description": description = value; break;
                case "essential":   essential = value.toLowerCase(); break;
                default: throw new InvalidTransactionException("Unknown field: " + key);
            }
        }
        double amount;
        try {
            amount = Double.parseDouble(amountText.replace(",", ""));
        } catch (NumberFormatException e) {
            throw new InvalidTransactionException("Amount must be a number, e.g. 12.50.");
        }
        LocalDate date;
        try {
            date = dateText.isEmpty() ? LocalDate.now() : LocalDate.parse(dateText);
        } catch (DateTimeException e) {
            throw new InvalidTransactionException("Date must look like 2026-12-10.");
        }
        if (type.equals("income")) return app.addIncome(date, amount, source);
        if (type.equals("expense")) {
            if (!essential.equals("true") && !essential.equals("false")) {
                throw new InvalidTransactionException("essential must be true or false.");
            }
            return app.addExpense(date, amount, category, essential.equals("true"), description);
        }
        throw new InvalidTransactionException("type must be income or expense.");
    }

    // ============================================================ JSON builders (plain Strings)

    static String esc(String s) {
        return AIHelper.escape(s == null ? "" : s);
    }

    private static String transactionJson(Transaction t) {
        String json = String.format(Locale.US,
                "{\"id\":\"%s\",\"type\":\"%s\",\"date\":\"%s\",\"amount\":%.2f,\"balanceImpact\":%.2f,\"description\":\"%s\",\"origin\":\"%s\"",
                t.getId(), t.getType(), t.getDate(), t.getAmount(), t.getBalanceImpact(), esc(t.getDescription()), t.getOrigin());
        if (t instanceof Expense) {
            Expense e = (Expense) t;
            json += ",\"category\":\"" + esc(e.getCategory()) + "\",\"essential\":" + e.isEssential();
        }
        return json + "}";
    }

    private static String transactionsJson(FinanceManager fm) {
        StringBuilder sb = new StringBuilder("{\"transactions\":[");
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            if (i > 0) sb.append(",");
            sb.append(transactionJson(fm.getTransaction(i)));
        }
        return sb.append("]}").toString();
    }

    private static String goalsJson(FinanceManager fm) {
        return String.format(Locale.US, "{\"status\":\"ok\",\"goals\":%s,\"protectedSavings\":%.2f}",
                goalsArray(fm), fm.getProtectedSavings());
    }

    private static String goalsArray(FinanceManager fm) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < fm.getGoalCount(); i++) {
            SavingsGoal g = fm.getGoal(i);
            if (i > 0) sb.append(",");
            sb.append(String.format(Locale.US, "{\"name\":\"%s\",\"target\":%.2f,\"saved\":%.2f,\"progressPercent\":%.1f}",
                    esc(g.getName()), g.getTarget(), g.getSaved(), g.getProgressPercent()));
        }
        return sb.append("]").toString();
    }

    private static String profileJson(CentsibleApp app) {
        FinanceManager fm = app.getFinance();
        synchronized (app) {
            if (!fm.hasProfile()) throw new IllegalStateException("Profile not set up yet.");
            return String.format(Locale.US,
                "{\"name\":\"%s\",\"setupDate\":\"%s\",\"startingFunds\":%.2f,\"currentFunds\":%.2f,"
              + "\"protectedSavings\":%.2f,\"remainingEssentials\":%.2f,\"unreservedFunds\":%.2f,\"transactions\":%d,\"goals\":%s}",
                esc(fm.getStudentName()), fm.getSetupDate(), fm.getStartingFunds(), fm.getCurrentFunds(),
                fm.getProtectedSavings(), fm.getRemainingEssentials(), fm.getUnreservedFunds(),
                fm.getTransactionCount(), goalsArray(fm));
        }
    }
}
