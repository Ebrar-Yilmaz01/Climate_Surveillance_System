package at.qe.skeleton.exceptions;

/**
 * Exception indicating that a privacy rule prevents access to the requested data.
 */
public class PrivacyViolationException extends RuntimeException {

    /**
     * Creates a new privacy violation exception with the given message.
     *
     * @param message detail message for the error response
     */
    public PrivacyViolationException(String message) {
        super(message);
    }
}

