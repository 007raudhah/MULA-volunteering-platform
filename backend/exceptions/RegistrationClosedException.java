package exceptions;

/**
 * Thrown when a volunteer attempts to register for a programme after its
 * 72-hour pre-event registration cutoff (logistics must be sent to the NGO in time).
 */
public class RegistrationClosedException extends Exception {
    public RegistrationClosedException(String message) {
        super(message);
    }
}
