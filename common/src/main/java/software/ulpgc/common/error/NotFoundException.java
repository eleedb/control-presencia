package software.ulpgc.common.error;

/** The requested resource does not exist. */
public class NotFoundException extends DomainException {
    public NotFoundException(String message) {
        super(message);
    }
}
