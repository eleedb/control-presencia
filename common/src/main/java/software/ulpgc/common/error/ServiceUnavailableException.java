package software.ulpgc.common.error;

/**
 * Another service of the system did not answer (down, no network...) or failed with an error
 * that does not match any known business error.
 */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }

    public ServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
