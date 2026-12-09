import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Local HTTP endpoints that let the website (localhost) feed Farihin's classes.
 *   POST /api/profile    plain text, see SessionPosition
 *   POST /api/expenses   plain text, see IntelligenceService.loadExpenses
 *   GET  /api/dashboard  JSON
 * Kefin: call IntelligenceApi.register(server, service) once in WebServer, and
 * IntelligenceApi.buildAssessResponse(service, price) inside /api/assess.
 * Owner: Farihin
 */
public final class IntelligenceApi {
    private static final int MAX_BODY = 64 * 1024;

    private IntelligenceApi() { }

    public static void register(HttpServer server, IntelligenceService service) {
        server.createContext("/api/profile", exchange -> handle(exchange, service, "POST", (body) -> {
            service.loadProfile(body, LocalDate.now());
            return "{\"status\":\"saved\"}";
        }));
        server.createContext("/api/expenses", exchange -> handle(exchange, service, "POST", (body) -> {
            service.loadExpenses(body);
            return "{\"status\":\"saved\"}";
        }));
        server.createContext("/api/dashboard", exchange -> handle(exchange, service, "GET", (body) ->
            service.dashboardJson(LocalDate.now())));
    }

    /** What an endpoint does with the request body. */
    private interface Action { String run(String body); }

    private static void handle(HttpExchange exchange, IntelligenceService service, String method, Action action) throws IOException {
        int status;
        String response;
        try {
            if (!isAllowedRequest(exchange)) {
                status = 403;
                response = "{\"message\":\"Forbidden.\"}";
            } else if (!exchange.getRequestMethod().equals(method)) {
                status = 405;
                response = "{\"message\":\"" + method + " required.\"}";
            } else {
                String body = "";
                if (method.equals("POST")) {
                    byte[] raw = exchange.getRequestBody().readNBytes(MAX_BODY + 1);
                    if (raw.length > MAX_BODY) throw new IllegalArgumentException("Request too large.");
                    body = new String(raw, StandardCharsets.UTF_8);
                }
                response = action.run(body);
                status = 200;
            }
        } catch (IllegalStateException e) {
            status = 409;
            response = "{\"message\":\"" + IntelligenceService.escape(e.getMessage()) + "\"}";
        } catch (IllegalArgumentException | DateTimeException e) {
            status = 400;
            response = "{\"message\":\"" + IntelligenceService.escape(String.valueOf(e.getMessage())) + "\"}";
        } catch (RuntimeException e) {
            status = 500;
            response = "{\"message\":\"Unexpected server error.\"}";
        }
        send(exchange, status, response);
    }

    /**
     * Only the local website and the CentsibleSpends extension may talk to these endpoints.
     * - Host must be localhost/127.0.0.1 (blocks DNS-rebinding from other websites).
     * - Origin, if present, must be this local site or a Chrome extension (blocks other websites
     *   from posting data or probing your finances).
     */
    public static boolean isAllowedRequest(HttpExchange exchange) {
        int port = exchange.getHttpContext().getServer().getAddress().getPort();
        String host = exchange.getRequestHeaders().getFirst("Host");
        if (host == null || !(host.equals("localhost:" + port) || host.equals("127.0.0.1:" + port))) return false;
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        if (origin == null) return true;
        return origin.equals("http://localhost:" + port)
            || origin.equals("http://127.0.0.1:" + port)
            || origin.startsWith("chrome-extension://");
    }

    /** JSON for POST /api/assess once Java has verified the amount (price in RM). */
    public static String buildAssessResponse(IntelligenceService service, double price) {
        String amount = String.format(Locale.US, "%.2f", price);
        if (!service.isReady()) {
            return "{\"status\":\"pending\",\"currency\":\"MYR\",\"amount\":" + amount
                 + ",\"message\":\"Complete setup on the website to receive an affordability score.\"}";
        }
        AffordabilityCalculator.Result r = service.assess(price, LocalDate.now());
        return "{\"status\":\"success\",\"currency\":\"MYR\",\"amount\":" + amount + ", "
             + service.assessmentFields(r) + "}";
    }

    private static void send(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
