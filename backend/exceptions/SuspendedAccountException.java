package exceptions;

/**
 * Thrown when a suspended user attempts a restricted action such as programme registration.
 */
public class SuspendedAccountException extends Exception {
    public SuspendedAccountException(String message) {
        super(message);
    }
}
