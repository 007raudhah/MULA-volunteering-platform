package exceptions;

/**
 * Thrown when mandatory onboarding/profile fields are missing prior to event registration.
 */
public class IncompleteProfileException extends Exception {
    public IncompleteProfileException(String message) {
        super(message);
    }
}
