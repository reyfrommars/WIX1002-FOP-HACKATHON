import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Offline deterministic conversion checks. Run with --live for real API integration. */
public class CurrencyConverterTest {
    static int passed;
    static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        System.out.println("PASS " + description); passed++;
    }
    static void rejected(String input, CurrencyConverter.RateFetcher provider) {
        try { CurrencyConverter.parse(input, provider); throw new AssertionError("Accepted " + input); }
        catch (IllegalArgumentException expected) { check(true, "Rejected " + input); }
    }
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--live")) {
            CurrencyConverter.Quote q = CurrencyConverter.parse("USD 50");
            System.out.println(q.jsonFields()); return;
        }
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        int[] calls = {0};
        CurrencyConverter.RateFetcher fixture = code -> {
            calls[0]++;
            String rate = code.equals("IDR") ? "0.00028" : "4.50";
            return CurrencyConverter.parseResponse("{\"date\":\"" + today + "\",\"base\":\"" + code + "\",\"quote\":\"MYR\",\"rate\":" + rate + "}", code, Instant.now());
        };
        check(CurrencyConverter.parse("RM 225", fixture).myrAmount.equals(new BigDecimal("225.00")), "MYR unchanged");
        check(calls[0] == 0, "MYR does not need network");
        CurrencyConverter.Quote usd = CurrencyConverter.parse("USD 50", fixture);
        check(usd.myrAmount.equals(new BigDecimal("225.00")), "USD fixture conversion");
        check(usd.rateDate.equals(today), "Rate date retained");
        check(CurrencyConverter.parse("50 USD", fixture).myrAmount.equals(usd.myrAmount), "Suffix currency supported");
        check(calls[0] == 1, "Rate cached");
        check(CurrencyConverter.parse("US$50", fixture).myrAmount.equals(usd.myrAmount), "Explicit US dollar symbol");
        check(CurrencyConverter.parse("Rp1,000,000", fixture).myrAmount.equals(new BigDecimal("280.00")), "IDR grouping and small rate");
        rejected("$50",fixture); rejected("¥100",fixture); rejected("USD 0",fixture); rejected("USD -1",fixture); rejected("USD 50 @ 4.50",fixture); rejected("USD 12,34",fixture); rejected("RM 999999999999",fixture);
        try { CurrencyConverter.parse("SGD 50", code -> {throw new IOException("offline");}); throw new AssertionError("Should reject outage"); }
        catch (CurrencyConverter.RateUnavailableException expected) { check(true,"No invented rate during outage"); }
        try { CurrencyConverter.parseResponse("{\"base\":\"EUR\",\"quote\":\"MYR\",\"date\":\""+today+"\",\"rate\":4.5}","USD",Instant.now()); throw new AssertionError("Wrong pair accepted"); }
        catch(IOException expected) { check(true,"Incorrect currency pair rejected"); }
        try { CurrencyConverter.parse("CAD 50", code -> new CurrencyConverter.Rate(new BigDecimal("4.5"),today.minusDays(8),Instant.now())); throw new AssertionError("Stale rate accepted"); }
        catch(CurrencyConverter.RateUnavailableException expected) {check(true,"Stale rate rejected");}
        System.out.println("RESULT: " + passed + " passed");
    }
}
