package exceptions;

/**
 * Thrown when reading from or writing to pipe-delimited .txt persistence files fails.
 */
public class DataPersistenceException extends Exception {
    public DataPersistenceException(String message) {
        super(message);
    }

    public DataPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
