/**
 * Thrown when a transaction (income or expense) has invalid data,
 * e.g. a negative amount, a missing date or a corrupt line in a .txt file.
 *
 * It is a CHECKED exception, so every caller must deal with it. It is caught at
 * the two boundaries of the program and turned into a readable message:
 *   - FinanceApi   (website / extension)  -> HTTP 400 {"message": "..."}
 *   - ConsoleMenu  (Scanner menu)         -> "Error: ..." printed to the screen
 */
public class InvalidTransactionException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidTransactionException(String message) {
        super(message);
    }
}
