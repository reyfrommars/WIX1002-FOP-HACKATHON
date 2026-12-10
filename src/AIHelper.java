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

/** ILMU text explanations and image extraction. Screenshots and image replies are never logged locally. */
public class AIHelper {
    private static final String DEFAULT_URL = "https://api.ilmu.ai/v1/chat/completions";
    private static final String DEFAULT_MODEL = "ilmu-mini-v3.3";
    private static final String DEFAULT_VISION_MODEL = "ilmu-vision-v1.3";
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private static final int READ_TIMEOUT_MS = 12000;
    static final int MAX_IMAGE_BYTES = 4_000_000;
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
    private String lastPrompt = null;
    private String lastReply = null;

    public AIHelper(String configFile, String logFile) {
        this.configFile = configFile;
        this.logFile = logFile;
        readConfig();
    }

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

    public boolean isConfigured() {
        return !apiKey.isEmpty() && !apiKey.equals("YOUR_API_KEY_HERE");
    }
    public String getLastError() { return lastError; }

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

    public String explainPurchase(AffordabilityCalculator.Result result) {
        return ask("A student is thinking about buying something. " + result.toPromptSummary()
                + " Explain whether this purchase fits their budget and give one practical tip.");
    }
    public String explainOutlook(String facts) {
        return ask("Here is a student's monthly financial outlook calculated by Java: " + facts
                + " Summarise what this means for them and give one practical tip.");
    }

    /** Existing console interface: delegates to the same bounded, in-memory image method. */
    public synchronized String askWithImage(String prompt, Path image) {
        try (InputStream in = Files.newInputStream(image)) {
            byte[] bytes = in.readNBytes(MAX_IMAGE_BYTES + 1);
            String name = image.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
            String mime = name.endsWith(".png") ? "image/png" :
                (name.endsWith(".jpg") || name.endsWith(".jpeg")) ? "image/jpeg" : "";
            return askWithImage(prompt, bytes, mime);
        } catch (IOException e) {
            lastError = "Could not read image.";
            return null;
        }
    }

    /** Upload interface: no temporary files, no screenshot or extracted reply in ai_log.txt. */
    public synchronized String askWithImage(String prompt, byte[] bytes, String mime) {
        if (bytes == null || bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) {
            lastError = "Image must be between 1 byte and 4 MB.";
            return null;
        }
        if (!validImage(bytes, mime)) {
            lastError = "Only matching PNG or JPEG images are supported.";
            return null;
        }
        String dataUrl = "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
        String body = "{\"model\":\"" + escape(visionModel) + "\",\"max_tokens\":300,\"messages\":["
                + "{\"role\":\"user\",\"content\":["
                + "{\"type\":\"text\",\"text\":\"" + escape(prompt) + "\"},"
                + "{\"type\":\"image_url\",\"image_url\":{\"url\":\"" + dataUrl + "\"}}]}]}";
        return send(body);
    }

    static boolean validImage(byte[] b, String mime) {
        if (b == null) return false;
        if ("image/png".equals(mime)) {
            int[] signature = {137,80,78,71,13,10,26,10};
            if (b.length <= signature.length) return false;
            for (int i = 0; i < signature.length; i++) if ((b[i] & 255) != signature[i]) return false;
            return true;
        }
        return "image/jpeg".equals(mime) && b.length > 4 && (b[0] & 255) == 255 &&
            (b[1] & 255) == 216 && (b[2] & 255) == 255 &&
            (b[b.length-2] & 255) == 255 && (b[b.length-1] & 255) == 217;
    }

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
    public static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int)c));
                    else sb.append(c);
            }
        }
        return sb.toString();
    }
    static String extractContent(String json) {
        int choices = json.indexOf("\"choices\"");
        if (choices == -1) return null;
        int message = json.indexOf("\"message\"", choices);
        if (message == -1) return null;
        return extractString(json.substring(message), "\"content\"");
    }
    static String extractString(String json, String quotedKey) {
        int k = json.indexOf(quotedKey);
        if (k == -1) return null;
        int i = k + quotedKey.length();
        while (i < json.length() && (json.charAt(i) == ' ' || json.charAt(i) == ':' || json.charAt(i) == '\n'
                || json.charAt(i) == '\r' || json.charAt(i) == '\t')) i++;
        if (i >= json.length() || json.charAt(i) != '"') return null;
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
                    default: sb.append(e);
                }
            } else sb.append(c);
        }
        return null;
    }
    private void log(String question, String reply) {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String entry = "[" + time + "] model=" + model + System.lineSeparator()
                + question + System.lineSeparator() + "REPLY: " + reply + System.lineSeparator()
                + "----" + System.lineSeparator();
        try {
            Files.writeString(Path.of(logFile), entry, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.out.println("Warning: could not write " + logFile + ": " + e.getMessage());
        }
    }
}
