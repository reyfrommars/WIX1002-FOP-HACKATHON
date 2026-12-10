import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.LocalDate;

/**
 * Saves the financial records to local .txt files and reloads them on startup.
 *
 *   data/profile.txt       setupDate=2026-12-10, then the profile lines from the website
 *   data/goals.txt         name|target|saved                     (one goal per line)
 *   data/transactions.txt  INCOME|T0001|2026-12-01|500.0|Allowance||APP
 *                          EXPENSE|T0002|2026-12-02|12.5|Lunch|APP|Food|false
 *
 * The type and ID are stored on every line, so reloading recreates Income/Expense
 * objects with the same IDs and dates. Bad lines are skipped with a readable warning.
 */
public class FileManager {
    private final Path folder;

    public FileManager(String folderName) {
        this.folder = Path.of(folderName);
    }

    public Path getFolder() { return folder; }

    // ============================================================ save

    public void saveAll(FinanceManager fm) throws IOException {
        Files.createDirectories(folder);

        StringBuilder profile = new StringBuilder();
        if (fm.hasProfile()) {
            profile.append("setupDate=").append(fm.getSetupDate()).append(System.lineSeparator());
            profile.append(fm.getProfileText().trim()).append(System.lineSeparator());
        }
        write("profile.txt", profile.toString());

        StringBuilder goals = new StringBuilder();
        for (int i = 0; i < fm.getGoalCount(); i++) {
            goals.append(fm.getGoal(i).toFileLine()).append(System.lineSeparator());
        }
        write("goals.txt", goals.toString());

        StringBuilder tx = new StringBuilder();
        for (int i = 0; i < fm.getTransactionCount(); i++) {
            tx.append(fm.getTransaction(i).toFileLine()).append(System.lineSeparator());
        }
        write("transactions.txt", tx.toString());
    }

    /** Writes to a temporary file first, then replaces the real file, so a crash never leaves half a file. */
    private void write(String name, String content) throws IOException {
        Path tmp = folder.resolve(name + ".tmp");
        Files.writeString(tmp, content, StandardCharsets.UTF_8);
        Files.move(tmp, folder.resolve(name), StandardCopyOption.REPLACE_EXISTING);
    }

    // ============================================================ load

    /** Loads everything into fm. Returns a list of warnings (empty if all lines were fine). */
    public String loadAll(FinanceManager fm) throws IOException {
        StringBuilder warnings = new StringBuilder();

        // profile
        Path profilePath = folder.resolve("profile.txt");
        if (Files.exists(profilePath)) {
            String[] lines = Files.readString(profilePath, StandardCharsets.UTF_8).split("\\r\\n|\\r|\\n");
            if (lines.length > 0 && lines[0].startsWith("setupDate=")) {
                try {
                    LocalDate setup = LocalDate.parse(lines[0].substring(10).trim());
                    StringBuilder body = new StringBuilder();
                    for (int i = 1; i < lines.length; i++) body.append(lines[i]).append("\n");
                    fm.setProfile(body.toString(), setup);
                } catch (DateTimeException | IllegalArgumentException e) {
                    warnings.append("profile.txt ignored: ").append(e.getMessage()).append("\n");
                }
            }
        }

        // goals (replace the goals that came from the profile text: goals.txt is newer)
        Path goalsPath = folder.resolve("goals.txt");
        if (Files.exists(goalsPath)) {
            fm.clearGoalsForLoad();
            String[] lines = Files.readString(goalsPath, StandardCharsets.UTF_8).split("\\r\\n|\\r|\\n");
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].trim().isEmpty()) continue;
                try {
                    fm.addGoal(SavingsGoal.fromFileLine(lines[i]));
                } catch (InvalidTransactionException e) {
                    warnings.append("goals.txt line ").append(i + 1).append(" skipped: ").append(e.getMessage()).append("\n");
                }
            }
        }

        // transactions
        Path txPath = folder.resolve("transactions.txt");
        if (Files.exists(txPath)) {
            String[] lines = Files.readString(txPath, StandardCharsets.UTF_8).split("\\r\\n|\\r|\\n");
            for (int i = 0; i < lines.length; i++) {
                if (lines[i].trim().isEmpty()) continue;
                try {
                    fm.addLoaded(Transaction.fromFileLine(lines[i]));
                } catch (InvalidTransactionException e) {
                    warnings.append("transactions.txt line ").append(i + 1).append(" skipped: ").append(e.getMessage()).append("\n");
                }
            }
        }
        return warnings.toString();
    }
}
