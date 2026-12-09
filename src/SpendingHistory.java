import java.time.LocalDate;
import java.util.Arrays;

/**
 * Stores dated historical spending records (uses an array + counter).
 * Owner: Farihin
 */
public class SpendingHistory {

    /** One dated expense. */
    public static class Record {
        private final int day, month, year;
        private final String category;
        private final double amount;
        private final boolean essential;

        public Record(int day, int month, int year, String category, double amount, boolean essential) {
            this.day = day;
            this.month = month;
            this.year = year;
            this.category = category;
            this.amount = amount;
            this.essential = essential;
        }

        public int getDay()          { return day; }
        public int getMonth()        { return month; }
        public int getYear()         { return year; }
        public String getCategory()  { return category; }
        public double getAmount()    { return amount; }
        public boolean isEssential() { return essential; }

        /** A single number identifying the month, e.g. Dec 2026 = 2026*12 + 11. */
        public int getMonthIndex()   { return year * 12 + (month - 1); }

        /** 0 = early (day 1-10), 1 = middle (11-20), 2 = late (21-end). */
        public int getPeriod()       { return day <= 10 ? 0 : (day <= 20 ? 1 : 2); }
    }

    private Record[] records = new Record[50];
    private int count = 0;

    public void addRecord(LocalDate date, String category, double amount, boolean essential) {
        addRecord(date.getDayOfMonth(), date.getMonthValue(), date.getYear(), category, amount, essential);
    }

    public void addRecord(int day, int month, int year, String category, double amount, boolean essential) {
        LocalDate.of(year, month, day); // throws DateTimeException if the date is invalid
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Expense amount must be a positive number.");
        }
        if (category == null || category.trim().isEmpty()) category = "Other";
        if (count == records.length) {
            records = Arrays.copyOf(records, records.length * 2);
        }
        records[count++] = new Record(day, month, year, category.trim(), amount, essential);
    }

    public int getCount()          { return count; }
    public boolean isEmpty()       { return count == 0; }

    public Record getRecord(int i) {
        if (i < 0 || i >= count) throw new IndexOutOfBoundsException("No record at index " + i);
        return records[i];
    }

    /** Month indexes (see Record.getMonthIndex) that have at least one record. */
    public int[] getDistinctMonthIndexes() {
        int[] tmp = new int[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            int idx = records[i].getMonthIndex();
            boolean found = false;
            for (int j = 0; j < n; j++) {
                if (tmp[j] == idx) { found = true; break; }
            }
            if (!found) tmp[n++] = idx;
        }
        return Arrays.copyOf(tmp, n);
    }

    /** Total optional (non-essential) spending in a given month. */
    public double totalOptionalInMonth(int year, int month) {
        double total = 0;
        for (int i = 0; i < count; i++) {
            Record r = records[i];
            if (!r.isEssential() && r.getYear() == year && r.getMonth() == month) total += r.getAmount();
        }
        return total;
    }

    /** Category with the highest total optional spending. */
    public String getTopOptionalCategory() {
        String[] names = new String[count];
        double[] totals = new double[count];
        int n = 0;
        for (int i = 0; i < count; i++) {
            Record r = records[i];
            if (r.isEssential()) continue;
            int idx = -1;
            for (int j = 0; j < n; j++) {
                if (names[j].equalsIgnoreCase(r.getCategory())) { idx = j; break; }
            }
            if (idx == -1) { names[n] = r.getCategory(); idx = n++; }
            totals[idx] += r.getAmount();
        }
        if (n == 0) return "Not enough data";
        int best = 0;
        for (int j = 1; j < n; j++) if (totals[j] > totals[best]) best = j;
        return names[best];
    }
}
