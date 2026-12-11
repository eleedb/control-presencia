package software.ulpgc.common.error;

/** Unexpected failure while accessing the database. */
public class PersistenceException extends RuntimeException {
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
