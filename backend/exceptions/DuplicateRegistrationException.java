package exceptions;

/**
 * Thrown when a volunteer attempts to register twice for the same active programme.
 */
public class DuplicateRegistrationException extends Exception {
    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
