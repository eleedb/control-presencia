package software.ulpgc.common.error;

/** The operation clashes with the current state (for example, a duplicated id). */
public class ConflictException extends DomainException {
    public ConflictException(String message) {
        super(message);
    }
}
