package software.ulpgc.architecture.ports.out;

import software.ulpgc.architecture.model.FormSession;

import java.time.Instant;
import java.util.Optional;

/** Storage of the form sessions opened when a QR is scanned. */
public interface FormSessionRepository {
    void save(FormSession session);

    Optional<FormSession> find(String token);

    /**
     * Removes the session atomically. Returns false if it was already gone, which guarantees
     * that a form is only used once even if it is submitted twice at the same time.
     */
    boolean remove(String token);

    void removeExpired(Instant now);
}
