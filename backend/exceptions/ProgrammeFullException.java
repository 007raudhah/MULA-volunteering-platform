package exceptions;

/**
 * Thrown when a volunteer attempts to register for a programme whose slot quota is full.
 */
public class ProgrammeFullException extends Exception {
    public ProgrammeFullException(String message) {
        super(message);
    }
}
