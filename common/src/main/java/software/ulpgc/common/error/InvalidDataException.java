package software.ulpgc.common.error;

/** The received data breaks the domain rules. */
public class InvalidDataException extends DomainException {
    public InvalidDataException(String message) {
        super(message);
    }
}
