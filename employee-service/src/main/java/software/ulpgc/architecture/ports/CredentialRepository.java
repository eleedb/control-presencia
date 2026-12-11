package software.ulpgc.architecture.ports;

import java.util.Optional;

/** Storage of each employee's PIN (already transformed by the {@link PinHasher}). */
public interface CredentialRepository {
    Optional<String> findPinHash(String employeeId);

    void savePinHash(String employeeId, String pinHash);

    void deletePinHash(String employeeId);
}
