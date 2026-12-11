package software.ulpgc.architecture.domain.control;

import software.ulpgc.architecture.ports.CredentialRepository;
import software.ulpgc.architecture.ports.PinHasher;
import software.ulpgc.common.error.InvalidDataException;

/**
 * Everything related to the employees' PIN: format validation, transformation with the {@link PinHasher},
 * storage and checking. The PIN is never stored as typed.
 */
public class PinCredentials {
    private static final String PIN_FORMAT = "\\d{4,8}";

    private final CredentialRepository credentials;
    private final PinHasher hasher;

    public PinCredentials(CredentialRepository credentials, PinHasher hasher) {
        this.credentials = credentials;
        this.hasher = hasher;
    }

    /** Checks the format of the PIN and returns it transformed, ready to be saved. Writes nothing. */
    public String hash(String employeeId, String pin) {
        requireValidPin(pin);
        return hasher.hash(employeeId, pin);
    }

    public void save(String employeeId, String pinHash) {
        credentials.savePinHash(employeeId, pinHash);
    }

    public void delete(String employeeId) {
        credentials.deletePinHash(employeeId);
    }

    /** Whether {@code pin} matches the employee's stored PIN. */
    public boolean matches(String employeeId, String pin) {
        if (pin == null) return false;
        return credentials.findPinHash(employeeId)
                .map(stored -> hasher.matches(employeeId, pin, stored))
                .orElse(false);
    }

    private static void requireValidPin(String pin) {
        if (pin == null || !pin.matches(PIN_FORMAT))
            throw new InvalidDataException("El PIN debe tener entre 4 y 8 dígitos");
    }
}
