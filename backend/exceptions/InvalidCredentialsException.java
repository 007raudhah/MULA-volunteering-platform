package exceptions;

/**
 * Thrown when login credentials, OTP codes, or 2FA tokens fail verification.
 */
public class InvalidCredentialsException extends Exception {
    public InvalidCredentialsException(String message) {
        super(message);
    }
}
