import java.util.Scanner;

/**
 * Console version of CentsibleSpends.
 * Run from the project folder:  java src/Main.java   (JDK 22+)  or compile first (see README).
 * Option 13 also starts the website on http://localhost:8080 with the same data.
 */
public class Main {
    public static void main(String[] args) {
        CentsibleApp app = new CentsibleApp("data", "reports", "config.txt", "ai_log.txt");
        String warnings = app.load();
        if (!warnings.isEmpty()) System.out.print("Data warnings:\n" + warnings);
        if (!app.getAI().isConfigured()) {
            System.out.println("Note: no ILMU API key in config.txt - AI explanations are off, everything else works.");
        }
        Scanner in = new Scanner(System.in);
        new ConsoleMenu(app, in).run();
        System.exit(0);   // also stops the website server if it was started from the menu
    }
}
