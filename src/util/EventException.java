package util;

/**
 * Custom exception thrown when an event or registration rule is violated.
 */
public class EventException extends Exception {

    /**
     * Creates an EventException with a clear error message.
     *
     * @param message explanation of what went wrong
     */
    public EventException(String message) {
        super(message);
    }

    /**
     * Creates an EventException with a message and the original cause.
     *
     * @param message explanation of what went wrong
     * @param cause   underlying exception
     */
    public EventException(String message, Throwable cause) {
        super(message, cause);
    }
}