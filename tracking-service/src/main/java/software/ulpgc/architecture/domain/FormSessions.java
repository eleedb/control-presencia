package software.ulpgc.architecture.domain;

import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.ports.out.FormSessionRepository;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * The form sessions currently open. It applies the expiry rule on top of the {@link FormSessionRepository},
 * so whoever asks for a session always gets one that is still valid.
 */
public class FormSessions {
    private final FormSessionRepository repository;
    private final Clock clock;

    public FormSessions(FormSessionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** Adds a new session and discards the ones that have already expired. */
    public void add(FormSession session) {
        repository.removeExpired(clock.instant());
        repository.save(session);
    }

    /** The open session with that token, if it is still valid. */
    public FormSession find(String token) {
        Optional<FormSession> session = token == null ? Optional.empty() : repository.find(token);
        Instant now = clock.instant();
        return session.filter(s -> !s.isExpired(now))
                .orElseThrow(() -> new RegistrationException("El formulario ha caducado. Vuelve a escanear el código QR.", false));
    }

    public void update(FormSession session) {
        repository.save(session);
    }

    /** Returns false if the session was already gone (see {@link FormSessionRepository#remove}). */
    public boolean remove(FormSession session) {
        return repository.remove(session.token());
    }
}
