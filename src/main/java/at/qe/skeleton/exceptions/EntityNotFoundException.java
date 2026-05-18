package at.qe.skeleton.exceptions;

/**
 * Exception indicating that a requested entity was not found.
 */
public class EntityNotFoundException extends RuntimeException {

    /**
     * Creates a new not-found exception with the given message.
     *
     * @param message detail message for the error response
     */
    public EntityNotFoundException(String message) {
        super(message);
    }
}

