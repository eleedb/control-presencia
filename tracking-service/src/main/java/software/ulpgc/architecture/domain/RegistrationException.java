package software.ulpgc.architecture.domain;

/** The record could not be registered. The message is meant to be shown to the employee. */
public class RegistrationException extends RuntimeException {
    private final boolean retryable;

    public RegistrationException(String message, boolean retryable) {
        super(message);
        this.retryable = retryable;
    }

    /** true if the employee can fix the data and send the same form again. */
    public boolean retryable() {
        return retryable;
    }
}
