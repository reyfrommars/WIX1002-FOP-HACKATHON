import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;

/**
 * Talks to the ILMU API (https://docs.ilmu.ai) with plain HttpURLConnection.
 * JSON requests are built with Strings and the reply is parsed with String methods (no libraries).
 *
 * config.txt (NOT committed, see config.example.txt):
 *   API_KEY=sk-...
 *   MODEL=ilmu-mini-v3.3              (optional)
 *   VISION_MODEL=ilmu-vision-v1.3     (optional, stretch feature)
 *   API_URL=https://api.ilmu.ai/v1/chat/completions   (optional)
 *
 * Java calculates. ILMU explains. If ILMU fails for any reason, ask() returns null and
 * getLastError() says why; the program keeps working with the Java assessment only.
 * Every reply that is shown to the student is appended to ai_log.txt.
 */
public class AIHelper {
    private static final String DEFAULT_URL = "https://api.ilmu.ai/v1/chat/completions";
    private static final String DEFAULT_MODEL = "ilmu-mini-v3.3";
    private static final String DEFAULT_VISION_MODEL = "ilmu-vision-v1.3";
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 12000;
    private static final String SYSTEM_PROMPT =
        "You are CentsibleSpends, a friendly financial assistant for Malaysian university students. "
      + "Explain the numbers you are given in simple English, in at most 3 short sentences. "
      + "Never invent or recalculate numbers; use the amounts exactly as given (in RM). "
      + "Do not give investment advice.";

    private final String configFile;
    private final String logFile;
    private String apiKey = "";
    private String apiUrl = DEFAULT_URL;
    private String model = DEFAULT_MODEL;
    private String visionModel = DEFAULT_VISION_MODEL;
    private String lastError = "";

    // tiny cache so refreshing the dashboard does not call ILMU again for the same numbers
    private String lastPrompt = null;
    private String lastReply = null;

    public AIHelper(String configFile, String logFile) {
        this.configFile = configFile;
        this.logFile = logFile;
        readConfig();
    }

    /** Reads KEY=value lines from config.txt. A missing file just means AI is switched off. */
    private void readConfig() {
        try {
            List<String> lines = Files.readAllLines(Path.of(configFile), StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
                if (key.equals("API_KEY")) apiKey = value;
                else if (key.equals("API_URL") && value.startsWith("https://")) apiUrl = value;
                else if (key.equals("MODEL") && !value.isEmpty()) model = value;
                else if (key.equals("VISION_MODEL") && !value.isEmpty()) visionModel = value;
            }
        } catch (IOException e) {
            apiKey = "";
        }
    }

    /** True when config.txt has a real key (not the placeholder). */
    public boolean isConfigured() {
        return !apiKey.isEmpty() && !apiKey.equals("YOUR_API_KEY_HERE");
    }

    public String getLastError() { return lastError; }

    // ============================================================ public API

    /** Sends one prompt to ILMU. Returns the reply text, or null if ILMU is unavailable. */
    public synchronized String ask(String prompt) {
        if (prompt == null || prompt.trim().isEmpty()) {
            lastError = "Empty prompt.";
            return null;
        }
        if (prompt.equals(lastPrompt) && lastReply != null) return lastReply;
        String body = "{\"model\":\"" + escape(model) + "\",\"max_tokens\":300,\"messages\":["
                + "{\"role\":\"system\",\"content\":\"" + escape(SYSTEM_PROMPT) + "\"},"
                + "{\"role\":\"user\",\"content\":\"" + escape(prompt) + "\"}]}";
        String reply = send(body);
        if (reply != null) {
            lastPrompt = prompt;
            lastReply = reply;
            log("PROMPT: " + prompt, reply);
        }
        return reply;
    }

    /** Personalised explanation of a Java assessment. Null if AI is unavailable. */
    public String explainPurchase(AffordabilityCalculator.Result result) {
        return ask("A student is thinking about buying something. " + result.toPromptSummary()
                + " Explain whether this purchase fits their budget and give one practical tip.");
    }

    /** Short explanation of the dashboard outlook. Null if AI is unavailable. */
    public String explainOutlook(String facts) {
        return ask("Here is a student's monthly financial outlook calculated by Java: " + facts
                + " Summarise what this means for them and give one practical tip.");
    }

    /**
     * STRETCH (ILMU Vision): sends a screenshot (PNG/JPG) and a question about it.
     * Uses the OpenAI-compatible image_url format with a base64 data URL.
     */
    public synchronized String askWithImage(String prompt, Path image) {
        byte[] bytes;
        try {
            if (Files.size(image) > 4_000_000) {
                lastError = "Image is larger than 4 MB.";
                return null;
            }
            bytes = Files.readAllBytes(image);
        } catch (IOException e) {
            lastError = "Could not read image: " + e.getMessage();
            return null;
        }
        String name = image.getFileName().toString().toLowerCase();
        String mime = name.endsWith(".png") ? "image/png" : (name.endsWith(".jpg") || name.endsWith(".jpeg")) ? "image/jpeg" : null;
        if (mime == null) {
            lastError = "Only .png, .jpg or .jpeg screenshots are supported.";
            return null;
        }
        String dataUrl = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
        String body = "{\"model\":\"" + escape(visionModel) + "\",\"max_tokens\":300,\"messages\":["
                + "{\"role\":\"user\",\"content\":["
                + "{\"type\":\"text\",\"text\":\"" + escape(prompt) + "\"},"
                + "{\"type\":\"image_url\",\"image_url\":{\"url\":\"" + dataUrl + "\"}}]}]}";
        String reply = send(body);
        if (reply != null) log("IMAGE: " + image.getFileName() + " | PROMPT: " + prompt, reply);
        return reply;
    }

    // ============================================================ HTTP

    private String send(String jsonBody) {
        if (!isConfigured()) {
            lastError = "ILMU API key not set. Copy config.example.txt to config.txt and add your key.";
            return null;
        }
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) URI.create(apiUrl).toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
            conn.setReadTimeout(READ_TIMEOUT_MS);
            conn.setDoOutput(true);
            conn.setRequestProperty("Authorization", "Bearer " + apiKey);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            try (OutputStream out = conn.getOutputStream()) {
                out.write(jsonBody.getBytes(StandardCharsets.UTF_8));
            }
            int status = conn.getResponseCode();
            InputStream in = status >= 200 && status < 300 ? conn.getInputStream() : conn.getErrorStream();
            String response = in == null ? "" : readAll(in);
            if (status < 200 || status >= 300) {
                String msg = extractString(response, "\"message\"");
                lastError = "ILMU returned HTTP " + status + (msg == null ? "" : ": " + msg);
                return null;
            }
            String content = extractContent(response);
            if (content == null || content.trim().isEmpty()) {
                lastError = "ILMU reply had no text.";
                return null;
            }
            lastError = "";
            return content.trim();
        } catch (IOException | RuntimeException e) {
            lastError = "Could not reach ILMU (" + e.getClass().getSimpleName() + ").";
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String readAll(InputStream in) throws IOException {
        try (InputStream input = in) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int n;
            while ((n = input.read(chunk)) != -1) {
                buffer.write(chunk, 0, n);
                if (buffer.size() > 1_000_000) throw new IOException("Reply too large.");
            }
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }

    // ============================================================ JSON with Strings

    /** Escapes text so it can be placed inside a JSON string. */
    public static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':  sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Finds choices[0].message.content in an OpenAI-style reply. */
    static String extractContent(String json) {
        int choices = json.indexOf("\"choices\"");
        if (choices == -1) return null;
        int message = json.indexOf("\"message\"", choices);
        if (message == -1) return null;
        return extractString(json.substring(message), "\"content\"");
    }

    /** Returns the string value that follows the given "key", or null if missing / not a string. */
    static String extractString(String json, String quotedKey) {
        int k = json.indexOf(quotedKey);
        if (k == -1) return null;
        int i = k + quotedKey.length();
        while (i < json.length() && (json.charAt(i) == ' ' || json.charAt(i) == ':' || json.charAt(i) == '\n'
                || json.charAt(i) == '\r' || json.charAt(i) == '\t')) i++;
        if (i >= json.length() || json.charAt(i) != '"') return null;   // e.g. "content": null
        StringBuilder sb = new StringBuilder();
        for (i = i + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '"') return sb.toString();
            if (c == '\\' && i + 1 < json.length()) {
                char e = json.charAt(++i);
                switch (e) {
                    case 'n': sb.append('\n'); break;
                    case 't': sb.append('\t'); break;
                    case 'r': sb.append('\r'); break;
                    case 'b': sb.append('\b'); break;
                    case 'f': sb.append('\f'); break;
                    case 'u':
                        if (i + 4 < json.length()) {
                            sb.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                            i += 4;
                        }
                        break;
                    default: sb.append(e);    // \" \\ \/
                }
            } else {
                sb.append(c);
            }
        }
        return null;   // unterminated string
    }

    // ============================================================ ai_log.txt

    private void log(String question, String reply) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String entry = "[" + time + "] model=" + (question.startsWith("IMAGE") ? visionModel : model) + System.lineSeparator()
                + question + System.lineSeparator()
                + "REPLY: " + reply + System.lineSeparator()
                + "----" + System.lineSeparator();
        try {
            Files.writeString(Path.of(logFile), entry, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("Warning: could not write " + logFile + ": " + e.getMessage());
        }
    }
}
