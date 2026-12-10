import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Automatic reference-rate conversion into the existing MYR ledger. No API key required. */
public final class CurrencyConverter {
    private static final String[] CODES = {"MYR","USD","SGD","EUR","GBP","AUD","CAD","IDR","CNY","JPY","HKD","INR"};
    private static final String CURRENCY = "(?:MYR|RM|USD|SGD|EUR|GBP|AUD|CAD|IDR|CNY|JPY|HKD|INR)";
    private static final String NUMBER = "(?:[0-9]{1,12}|[0-9]{1,3}(?:,[0-9]{3}){1,3})(?:\\.[0-9]{1,2})?";
    private static final Pattern PREFIX = Pattern.compile("^(" + CURRENCY + ")\\s*(" + NUMBER + ")$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SUFFIX = Pattern.compile("^(" + NUMBER + ")\\s*(" + CURRENCY + ")$", Pattern.CASE_INSENSITIVE);
    private static final BigDecimal MAX = new BigDecimal("999999999.99");
    private static final Rate[] CACHE = new Rate[CODES.length];
    private static final long CACHE_SECONDS = 3600, FALLBACK_SECONDS = 172800;
    private CurrencyConverter() { }

    public static final class RateUnavailableException extends RuntimeException {
        public RateUnavailableException(String message) { super(message); }
    }
    static final class Rate {
        final BigDecimal value;
        final LocalDate date;
        final Instant fetchedAt;
        Rate(BigDecimal value, LocalDate date, Instant fetchedAt) {
            this.value = value; this.date = date; this.fetchedAt = fetchedAt;
        }
    }
    public static final class Quote {
        public final String currency, source;
        public final BigDecimal originalAmount, rate, myrAmount;
        public final LocalDate rateDate;
        public final boolean fallback;
        private Quote(String currency, BigDecimal originalAmount, Rate rate, String source, boolean fallback) {
            this.currency = currency; this.originalAmount = originalAmount; this.rate = rate.value;
            this.rateDate = rate.date; this.source = source; this.fallback = fallback;
            this.myrAmount = originalAmount.multiply(rate.value).setScale(2, RoundingMode.HALF_UP);
            if (myrAmount.signum() <= 0 || myrAmount.compareTo(MAX) > 0)
                throw new IllegalArgumentException("Converted MYR amount must be between 0.01 and 999999999.99.");
        }
        public String jsonFields() {
            return "\"originalCurrency\":\"" + currency + "\",\"originalAmount\":" + originalAmount.toPlainString()
                + ",\"exchangeRateToMYR\":" + rate.toPlainString() + ",\"convertedAmountMYR\":" + myrAmount.toPlainString()
                + ",\"exchangeRateDate\":\"" + rateDate + "\",\"exchangeRateSource\":\"" + source + "\",\"exchangeRateFallback\":" + fallback;
        }
    }
    @FunctionalInterface interface RateFetcher { Rate fetch(String code) throws IOException; }
    public static Quote parse(String text) { return parse(text, CurrencyConverter::fetchRate); }
    // Inject a fixture in tests; production always calls Frankfurter.
    static Quote parse(String text, RateFetcher fetcher) {
        String input = text.replace('\u00A0',' ').replace('\u202F',' ').replaceAll("\\s+", " ").trim();
        // Only unambiguous symbols/prefixes. Never guess what bare $ or ¥ means.
        input = input.replaceFirst("(?i)^MYR\\s*(?=RM\\s*\\d)", "")
            .replaceFirst("(?i)^US\\s*\\$", "USD ").replaceFirst("(?i)^S\\$", "SGD ")
            .replaceFirst("(?i)^A\\$", "AUD ").replaceFirst("(?i)^Rp\\s*", "IDR ")
            .replaceFirst("^€", "EUR ").replaceFirst("^£", "GBP ").replaceFirst("^₹", "INR ")
            .replaceFirst("€$", " EUR").replaceFirst("£$", " GBP").trim();
        Matcher m = PREFIX.matcher(input);
        String code, amount;
        if (m.matches()) { code = m.group(1); amount = m.group(2); }
        else {
            m = SUFFIX.matcher(input);
            if (!m.matches()) throw new IllegalArgumentException("Use a clear currency code and decimal point, e.g. USD 50.00 or MYR 100.00. For ambiguous symbols such as $ or ¥, specify the currency code. Exchange rates are automatic.");
            amount = m.group(1); code = m.group(2);
        }
        code = code.toUpperCase(Locale.ROOT);
        if (code.equals("RM")) code = "MYR";
        BigDecimal original = new BigDecimal(amount.replace(",", ""));
        if (original.signum() <= 0) throw new IllegalArgumentException("Amount must be greater than zero.");
        if (code.equals("MYR")) return new Quote(code, original, new Rate(BigDecimal.ONE, LocalDate.now(ZoneOffset.UTC), Instant.now()), "MYR", false);
        return convertForeign(code, original, fetcher);
    }
    private static synchronized Quote convertForeign(String code, BigDecimal original, RateFetcher fetcher) {
        int index = 0;
        while (index < CODES.length && !CODES[index].equals(code)) index++;
        if (index == CODES.length) throw new IllegalArgumentException("Unsupported currency.");
        Instant now = Instant.now();
        Rate old = CACHE[index];
        if (usable(old, now, CACHE_SECONDS)) return new Quote(code, original, old, "Frankfurter", false);
        Rate fresh;
        try {
            fresh = fetcher.fetch(code);
            if (!usable(fresh, Instant.now(), CACHE_SECONDS)) throw new IOException("Invalid or stale reference rate");
        } catch (IOException | RuntimeException e) {
            if (usable(old, now, FALLBACK_SECONDS)) return new Quote(code, original, old, "Frankfurter", true);
            throw new RateUnavailableException("Exchange rate unavailable for " + code + ". Check your internet connection and try again. No affordability score was calculated.");
        }
        CACHE[index] = fresh;
        return new Quote(code, original, fresh, "Frankfurter", false);
    }
    private static boolean usable(Rate rate, Instant now, long maxAge) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return rate != null && rate.value.signum() > 0 && rate.value.compareTo(MAX) <= 0
            && !rate.date.isAfter(today) && !rate.date.isBefore(today.minusDays(7))
            && !rate.fetchedAt.isAfter(now) && Duration.between(rate.fetchedAt, now).getSeconds() <= maxAge;
    }
    private static Rate fetchRate(String code) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create("https://api.frankfurter.dev/v2/rate/" + code + "/MYR").toURL().openConnection();
        connection.setConnectTimeout(4000); connection.setReadTimeout(5000);
        connection.setInstanceFollowRedirects(false);
        connection.setRequestProperty("Accept", "application/json");
        try {
            if (connection.getResponseCode() != 200) throw new IOException("Exchange rate HTTP error");
            byte[] bytes;
            try (var stream = connection.getInputStream()) { bytes = stream.readNBytes(8193); }
            if (bytes.length > 8192) throw new IOException("Unexpected exchange rate response");
            return parseResponse(new String(bytes, StandardCharsets.UTF_8), code, Instant.now());
        } finally { connection.disconnect(); }
    }
    // Frankfurter v2 single-rate endpoint returns one flat object: date, base, quote, rate.
    static Rate parseResponse(String json, String code, Instant fetchedAt) throws IOException {
        String body = json.trim();
        if (!body.startsWith("{") || !body.endsWith("}")) throw new IOException("Invalid rate response");
        try {
            String base = field(body, "base", "\"([A-Z]{3})\"");
            String quote = field(body, "quote", "\"([A-Z]{3})\"");
            LocalDate date = LocalDate.parse(field(body, "date", "\"([0-9]{4}-[0-9]{2}-[0-9]{2})\""));
            BigDecimal rate = new BigDecimal(field(body, "rate", "([0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?)"));
            if (!base.equals(code) || !quote.equals("MYR") || rate.signum() <= 0 || rate.scale() > 30 || rate.compareTo(MAX) > 0)
                throw new IOException("Unexpected rate pair or value");
            return new Rate(rate, date, fetchedAt);
        } catch (RuntimeException e) { throw new IOException("Invalid exchange rate response", e); }
    }
    private static String field(String json, String key, String value) throws IOException {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*" + value + "\\s*(?=[,}])").matcher(json);
        if (!m.find()) throw new IOException("Missing rate field: " + key);
        String result = m.group(1);
        if (m.find()) throw new IOException("Duplicate rate field: " + key);
        return result;
    }
}
