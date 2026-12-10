import java.nio.file.Files;
import java.nio.file.Path;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.IOException;

public class WebServer {
    public static void main(String[] args) throws IOException {
        CentsibleApp app = new CentsibleApp("data", "reports", "config.txt", "ai_log.txt");
        String warnings = app.load();
        if (!warnings.isEmpty()) System.out.print("Data warnings:\n" + warnings);
        start(app);
        System.out.println("CentsibleSpends server started!");
        System.out.println("http://localhost:8080/");
        System.out.println("http://localhost:8080/health");
        System.out.println(app.getAI().isConfigured()
            ? "ILMU API key found in config.txt."
            : "ILMU API key not found: AI explanations are off (Java assessments still work).");
    }

    public static HttpServer start(CentsibleApp app) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 0);
        ApiSecurity.loadConfig("config.txt");
        FinanceApi.register(server, app);
        VisionApi.register(server, app);
        server.createContext("/health", exchange -> send(exchange, 200, "text/plain; charset=UTF-8", "CentsibleSpends backend is working!"));
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (!path.equals("/") && !path.equals("/index.html")) {
                boolean api = path.startsWith("/api/");
                send(exchange, 404, api ? "application/json; charset=UTF-8" : "text/plain; charset=UTF-8",
                    api ? "{\"message\":\"Unknown API endpoint.\"}" : "Not found");
                return;
            }
            send(exchange, 200, "text/html; charset=UTF-8", Files.readString(Path.of("website/index.html")));
        });
        server.createContext("/api/assess", exchange -> {
            int status;
            String response;
            if (!exchange.getRequestMethod().equals("POST")) {
                status = 405; response = "{\"message\":\"POST required.\"}";
            } else if (!ApiSecurity.isAllowed(exchange)) {
                status = 403; response = "{\"message\":\"Forbidden.\"}";
            } else {
                try {
                    byte[] body = exchange.getRequestBody().readNBytes(129);
                    if (body.length > 128) throw new IllegalArgumentException("Request too large.");
                    CurrencyConverter.Quote quote = CurrencyConverter.parse(new String(body, StandardCharsets.UTF_8));
                    double price = quote.myrAmount.doubleValue();
                    String json = FinanceApi.buildAssessResponse(app, price);
                    response = json.substring(0, json.length() - 1) + "," + quote.jsonFields() + "}";
                    status = 200;
                } catch (CurrencyConverter.RateUnavailableException e) {
                    status = 503; response = "{\"message\":\"" + FinanceApi.esc(e.getMessage()) + "\"}";
                } catch (IllegalArgumentException e) {
                    status = 400; response = "{\"message\":\"" + FinanceApi.esc(e.getMessage()) + "\"}";
                } catch (RuntimeException e) {
                    status = 500; response = "{\"message\":\"Assessment failed. Check the Java server.\"}";
                }
            }
            send(exchange, status, "application/json; charset=UTF-8", response);
        });
        server.start();
        return server;
    }

    private static void send(HttpExchange exchange, int status, String contentType, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try { exchange.getResponseBody().write(bytes); } finally { exchange.close(); }
    }
}
