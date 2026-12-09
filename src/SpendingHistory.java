import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * Stores dated historical spending records using a plain array and a counter.
 * Includes text-file helpers so Kefin's FileManager can save/reload records.
 * Owner: Farihin
 */
public class SpendingHistory {

    /** One dated expense. */
    public static class SpendingRecord {
        private final int day, month, year;
        private final String category;
        private final double amount;
        private final boolean essential;

        public SpendingRecord(int day, int month, int year, String category, double amount, boolean essential) {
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

        /** One number identifying the month, e.g. Dec 2026 = 2026*12 + 11. */
        public int getMonthIndex()   { return year * 12 + (month - 1); }

        /** 0 = early (day 1-10), 1 = middle (11-20), 2 = late (21-end). */
        public int getPeriod()       { return day <= 10 ? 0 : (day <= 20 ? 1 : 2); }

        /** File format: day|month|year|category|amount|essential */
        public String toFileLine() {
            return day + "|" + month + "|" + year + "|" + category + "|" + amount + "|" + essential;
        }
    }

    private SpendingRecord[] records = new SpendingRecord[50];
    private int count = 0;

    public void addRecord(LocalDate date, String category, double amount, boolean essential) {
        addRecord(date.getDayOfMonth(), date.getMonthValue(), date.getYear(), category, amount, essential);
    }

    public void addRecord(int day, int month, int year, String category, double amount, boolean essential) {
        try {
            LocalDate.of(year, month, day);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Invalid date: " + day + "/" + month + "/" + year);
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Expense amount must be a positive number.");
        }
        if (category == null || category.trim().isEmpty()) category = "Other";
        category = category.trim().replace('|', '-'); // '|' is our file separator
        if (count == records.length) grow();
        records[count++] = new SpendingRecord(day, month, year, category, amount, essential);
    }

    private void grow() {
        SpendingRecord[] bigger = new SpendingRecord[records.length * 2];
        for (int i = 0; i < count; i++) bigger[i] = records[i];
        records = bigger;
    }

    public int getCount()    { return count; }
    public boolean isEmpty() { return count == 0; }
    public void clear()      { count = 0; }

    public SpendingRecord getRecord(int i) {
        if (i < 0 || i >= count) throw new IndexOutOfBoundsException("No record at index " + i);
        return records[i];
    }

    /** Month indexes (see SpendingRecord.getMonthIndex) that have at least one record. */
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
        int[] result = new int[n];
        for (int j = 0; j < n; j++) result[j] = tmp[j];
        return result;
    }

    /** Total optional (non-essential) spending in a given month. */
    public double totalOptionalInMonth(int year, int month) {
        double total = 0;
        for (int i = 0; i < count; i++) {
            SpendingRecord r = records[i];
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
            SpendingRecord r = records[i];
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

    // ---------- text-file support (for Kefin's FileManager) ----------

    /** One line per record, ready to write to a .txt file. */
    public String[] toFileLines() {
        String[] lines = new String[count];
        for (int i = 0; i < count; i++) lines[i] = records[i].toFileLine();
        return lines;
    }

    /** Loads one line written by toFileLines(). Blank lines are ignored; bad lines throw IllegalArgumentException. */
    public void addFromFileLine(String line) {
        if (line == null || line.trim().isEmpty()) return;
        String[] p = line.trim().split("\\|");
        if (p.length != 6) throw new IllegalArgumentException("Corrupt spending record: " + line);
        try {
            addRecord(Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                      p[3], Double.parseDouble(p[4]), Boolean.parseBoolean(p[5]));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Corrupt spending record: " + line);
        }
    }
}
