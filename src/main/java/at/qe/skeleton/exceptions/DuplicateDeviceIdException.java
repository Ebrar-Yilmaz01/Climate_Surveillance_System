package at.qe.skeleton.exceptions;

/**
 * Exception indicating that a device identifier is already in use.
 */
public class DuplicateDeviceIdException extends RuntimeException {

    /**
     * Creates a new duplicate device identifier exception with the given message.
     *
     * @param message detail message for the error response
     */
    public DuplicateDeviceIdException(String message) {
        super(message);
    }
}

