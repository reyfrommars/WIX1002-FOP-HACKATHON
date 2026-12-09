import java.nio.file.Files;
import java.nio.file.Path;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.io.IOException;

public class WebServer {

    public static void main(String[] args) throws IOException {

        // Create a local web server
        HttpServer server = HttpServer.create(
            new InetSocketAddress("127.0.0.1", 8080), 0
        );

        // Farihin's intelligence layer: receives the website's data from localhost
        final IntelligenceService intelligence = new IntelligenceService();
        IntelligenceApi.register(server, intelligence);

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
// Temporary checkout assessment endpoint
// Financial algorithms will be integrated later

server.createContext("/api/assess", exchange -> {

    String response;
    int statusCode;

    if (!exchange.getRequestMethod().equals("POST")) {

        statusCode = 405;

        response =
            "{\"message\":\"POST required.\"}";

    } else if (!IntelligenceApi.isAllowedRequest(exchange)) {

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

                // Java assessment: score, risk, forecast (Farihin) - falls back to "pending" until setup is done
                response = IntelligenceApi.buildAssessResponse(intelligence, price);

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

        System.out.println("CentsibleSpends server started!");
        System.out.println("http://localhost:8080/health");
    }
}