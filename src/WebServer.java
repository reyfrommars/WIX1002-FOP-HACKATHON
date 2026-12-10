import java.nio.file.Files;
import java.nio.file.Path;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.IOException;

public class WebServer {

    public static void main(String[] args) throws IOException {

        // Reload saved financial data (data/*.txt) before accepting requests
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

    /** Starts the server on 127.0.0.1:8080. Also used by the console menu (Main). */
    public static HttpServer start(CentsibleApp app) throws IOException {

        // Create a local web server
        HttpServer server = HttpServer.create(
            new InetSocketAddress("127.0.0.1", 8080), 0
        );

        // Only this computer's website / extension may use the API
        ApiSecurity.loadConfig("config.txt");

        // Farihin's intelligence + Hafsa's finance classes, with .txt persistence (Kefin)
        FinanceApi.register(server, app);

        // Create a test endpoint
        server.createContext("/health", exchange -> {

            String response = "CentsibleSpends backend is working!";

            byte[] bytes = response.getBytes(
                StandardCharsets.UTF_8
            );

            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });

        // Start the server
        // Serve the onboarding website
server.createContext("/", exchange -> {

    String path = exchange.getRequestURI().getPath();

    // Unknown API paths get a JSON 404 instead of the website
    if (!path.equals("/") && !path.equals("/index.html")) {
        byte[] notFound = (path.startsWith("/api/")
            ? "{\"message\":\"Unknown API endpoint.\"}"
            : "Not found").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", path.startsWith("/api/")
            ? "application/json; charset=UTF-8" : "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(404, notFound.length);
        exchange.getResponseBody().write(notFound);
        exchange.close();
        return;
    }

    String html = Files.readString(
        Path.of("website/index.html")
    );

    byte[] bytes = html.getBytes(
        StandardCharsets.UTF_8
    );

    exchange.getResponseHeaders().set(
        "Content-Type", "text/html; charset=UTF-8"
    );

    exchange.sendResponseHeaders(200, bytes.length);
    exchange.getResponseBody().write(bytes);
    exchange.close();
});
// Checkout assessment endpoint: validates the RM amount, then Java scores it and ILMU explains it

server.createContext("/api/assess", exchange -> {

    String response;
    int statusCode;

    if (!exchange.getRequestMethod().equals("POST")) {

        statusCode = 405;

        response =
            "{\"message\":\"POST required.\"}";

    } else if (!ApiSecurity.isAllowed(exchange)) {

        statusCode = 403;

        response =
            "{\"message\":\"Forbidden.\"}";

    } else {

        byte[] requestBody =
            exchange.getRequestBody().readNBytes(129);

        String amount = new String(
    requestBody,
    StandardCharsets.UTF_8
)
.replace('\u00A0', ' ')
.replace('\u202F', ' ')
.replaceAll("\\s+", " ")
.trim();

// Support currency appearing after the amount
if (amount.matches("(?i).+\\s*(RM|MYR)$")) {

    amount = "RM " + amount
        .replaceFirst("(?i)\\s*(RM|MYR)$", "")
        .trim();

}

        if (requestBody.length > 128 ||
            !amount.matches(
                "(?i)^(RM|MYR)\\s*(\\d{1,9}|\\d{1,3}(,\\d{3}){1,2})(\\.\\d{1,2})?$"
            )) {

            statusCode = 400;

            response =
                "{\"message\":\"Please enter a valid RM amount.\"}";

        } else {

            String numericAmount = amount
                .replaceFirst("(?i)^(RM|MYR)\\s*", "")
                .replace(",", "");

            double price =
                Double.parseDouble(numericAmount);

            if (price <= 0) {

                statusCode = 400;

                response =
                    "{\"message\":\"Amount must be greater than zero.\"}";

            } else {

                System.out.println(
                    "Checkout amount received: RM" + price
                );

                statusCode = 200;

                // Java assessment: score, risk, forecast (Farihin) + ILMU explanation (Kefin).
                // Falls back to "pending" until setup is done, and works without AI.
                response = FinanceApi.buildAssessResponse(app, price);

            }

        }

    }

    byte[] bytes =
        response.getBytes(StandardCharsets.UTF_8);

    exchange.getResponseHeaders().set(
        "Content-Type",
        "application/json; charset=UTF-8"
    );

    exchange.sendResponseHeaders(
        statusCode, bytes.length
    );

    exchange.getResponseBody().write(bytes);

    exchange.close();

});
        server.start();
        return server;
    }
}
