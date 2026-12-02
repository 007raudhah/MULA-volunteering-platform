package exceptions;

/**
 * Thrown when attempting to register for or publish an unverified programme.
 */
public class UnverifiedProgrammeException extends Exception {
    public UnverifiedProgrammeException(String message) {
        super(message);
    }
}
