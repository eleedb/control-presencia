package software.ulpgc.common.error;

/**
 * Business error with a message meant for the user. Each subclass is a kind of failure
 * and the HTTP layer maps it to the right status code without the domain knowing anything about HTTP.
 */
public abstract class DomainException extends RuntimeException {
    protected DomainException(String message) {
        super(message);
    }
}
