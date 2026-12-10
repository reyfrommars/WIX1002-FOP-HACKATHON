import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Protects every /api endpoint from unauthorised requests.
 *
 * 1. The server only listens on 127.0.0.1, so other computers cannot connect at all.
 * 2. Farihin's IntelligenceApi.isAllowedRequest: Host must be localhost (blocks DNS rebinding),
 *    and a browser Origin must be this site or a Chrome extension (blocks other websites).
 * 3. Browsers mark requests made by other websites with "Sec-Fetch-Site: cross-site" - rejected.
 * 4. Optional: put EXTENSION_ID=your-extension-id in config.txt so only YOUR extension is accepted
 *    (find the id on chrome://extensions). Without it, any chrome-extension:// origin is accepted.
 */
public final class ApiSecurity {
    private static String extensionId = "";

    private ApiSecurity() { }

    public static void loadConfig(String configFile) {
        try {
            List<String> lines = Files.readAllLines(Path.of(configFile), StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line.trim().startsWith("EXTENSION_ID=")) extensionId = line.trim().substring(13).trim();
            }
        } catch (IOException e) {
            extensionId = "";
        }
    }

    public static boolean isAllowed(HttpExchange exchange) {
        if (!IntelligenceApi.isAllowedRequest(exchange)) return false;
        String fetchSite = exchange.getRequestHeaders().getFirst("Sec-Fetch-Site");
        if (fetchSite != null && fetchSite.equals("cross-site")) {
            String origin = exchange.getRequestHeaders().getFirst("Origin");
            if (origin == null || !origin.startsWith("chrome-extension://")) return false;
        }
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        if (origin != null && origin.startsWith("chrome-extension://") && !extensionId.isEmpty()) {
            return origin.equals("chrome-extension://" + extensionId);
        }
        return true;
    }
}
