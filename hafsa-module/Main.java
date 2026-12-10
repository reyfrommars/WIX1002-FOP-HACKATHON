import java.util.Scanner;

/**
 * Main - entry point for Hafsa's module (profile, income, expenses, validation).
 * Run from src/: javac *.java && java Main
 */
public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        FinanceManager fm = new FinanceManager();
        System.out.println("=== SpendSense AI - Profile, Income & Expenses ===");
        new ProfileMenu(fm, sc).show();
        System.out.println("Goodbye!");
        sc.close();
    }
}
