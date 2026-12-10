import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;

/** Offline fixture test: does not call ILMU or touch financial records. */
public class VisionApiTest {
    private static int passed;
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        System.out.println("PASS  " + name);
        passed++;
    }
    private static final byte[] PNG = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+j3V0AAAAASUVORK5CYII=");
    public static void main(String[] args) throws Exception {
        check(VisionApi.parseReply("currency=USD\nrawAmount=50.25\namount=50.25", true).contains("\"amount\":50.25"), "checkout amount");
        check(VisionApi.parseReply("currency=USD\nrawAmount=50.25\namount=50.25", true).contains("\"currency\":\"USD\""), "checkout currency");
        check(VisionApi.parseReply("currency=$\nrawAmount=50\namount=50", true).contains("\"currency\":null"), "ambiguous currency not guessed");
        check(VisionApi.parseReply("currency=UNKNOWN\nrawAmount=UNKNOWN\namount=UNKNOWN", true).contains("\"amount\":null"), "unknown amount stays null");
        check(VisionApi.parseReply("currency=MYR\nrawAmount=0\namount=0", true).contains("\"amount\":null"), "zero checkout rejected");
        check(VisionApi.parseReply("currency=MYR\nrawAmount=-5\namount=-5", true).contains("\"amount\":null"), "negative checkout rejected");
        check(VisionApi.parseReply("currency=MYR\nrawAmount=12.00\namount=12.00\namount=13.00", true).contains("\"amount\":null"), "conflicting amount rejected");
        check(VisionApi.parseReply("currency=RM\nbalance=0\nmoneyIn=1200\nmoneyOut=UNKNOWN", false).equals("{\"status\":\"review\",\"currency\":\"MYR\",\"balance\":0,\"moneyIn\":1200,\"moneyOut\":null}"), "finance extraction, zero balance and unknown outflow");
        check(VisionApi.parseReply("currency=MYR\nbalance=1,200", false).contains("\"balance\":null"), "malformed numbers rejected");
        check(VisionApi.parseReply("currency=MYR\nrawAmount=239.00\namount=239.00", true).contains("\"amount\":239.00"), "RM239.00 preserved");
        check(VisionApi.parseReply("currency=MYR\nrawAmount=239.00\namount=23900", true).contains("\"amount\":null"), "100x decimal-loss discrepancy rejected");
        check(VisionApi.parseReply("currency=MYR\nrawAmount=23900\namount=239.00", true).contains("\"amount\":null"), "reverse discrepancy rejected");
        check(VisionApi.parseReply("currency=USD\nrawAmount=1,234.56\namount=1234.56", true).contains("\"amount\":1234.56"), "grouped decimal preserved");
        check(VisionApi.parseReply("currency=IDR\nrawAmount=23900\namount=23900", true).contains("\"amount\":23900"), "legitimate whole-number currency preserved");
        check(VisionApi.parseReply("currency=MYR\namount=23900", true).contains("\"amount\":null"), "missing printed amount rejected");
        check(VisionApi.parseReply("currency=MYR\nrawAmount=239,00\namount=23900", true).contains("\"amount\":null"), "invalid grouping rejected");
        check(AIHelper.validImage(PNG,"image/png"), "PNG signature accepted");
        check(!AIHelper.validImage(PNG,"image/jpeg"), "mismatched MIME rejected");
        check(!AIHelper.validImage(new byte[]{1,2,3},"image/png"), "invalid image rejected");
        AIHelper fake = new AIHelper("__vision_test_nonexistent_config__", "__vision_test_unused_log__") {
            @Override public boolean isConfigured() { return true; }
            @Override public synchronized String askWithImage(String prompt, byte[] bytes, String mime) {
                return "currency=USD\nrawAmount=50.25\namount=50.25";
            }
        };
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/api/vision/checkout", ex -> VisionApi.handle(ex,fake,true));
        server.start();
        try {
            String url = "http://127.0.0.1:"+server.getAddress().getPort()+"/api/vision/checkout";
            HttpClient client = HttpClient.newHttpClient();
            HttpResponse<String> response = send(client,url,"image/png",true,PNG);
            check(response.statusCode()==200 && response.body().contains("50.25"),"HTTP extraction response");
            check(send(client,url,"image/png",false,PNG).statusCode()==400,"consent required");
            check(send(client,url,"text/plain",true,PNG).statusCode()==415,"unsupported type rejected");
            check(send(client,url,"image/png",true,new byte[]{1,2,3}).statusCode()==400,"invalid bytes rejected by endpoint");
            check(send(client,url,"image/png",true,new byte[AIHelper.MAX_IMAGE_BYTES+1]).statusCode()==413,"oversize rejected");
            check(client.send(HttpRequest.newBuilder(URI.create(url)).GET().build(),HttpResponse.BodyHandlers.ofString()).statusCode()==405,"GET not allowed");
            HttpRequest foreign = HttpRequest.newBuilder(URI.create(url)).header("Content-Type","image/png").header("X-Vision-Consent","yes").header("Origin","https://example.com").POST(HttpRequest.BodyPublishers.ofByteArray(PNG)).build();
            check(client.send(foreign,HttpResponse.BodyHandlers.ofString()).statusCode()==403,"foreign browser origin rejected");
        } finally { server.stop(0); }
        System.out.println("RESULT: "+passed+" passed, 0 failed (offline fixtures)");
    }
    private static HttpResponse<String> send(HttpClient c,String url,String mime,boolean consent,byte[] bytes) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).header("Content-Type",mime);
        if (consent) b.header("X-Vision-Consent","yes");
        return c.send(b.POST(HttpRequest.BodyPublishers.ofByteArray(bytes)).build(),HttpResponse.BodyHandlers.ofString());
    }
}
