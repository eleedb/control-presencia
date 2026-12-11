package software.ulpgc.infrastructure.session;

import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.ports.out.FormSessionRepository;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sessions. Enough for a single terminal: if the service restarts, open forms
 * expire and the employee scans again. For several instances the port would be implemented with a shared
 * database without touching the use case.
 */
public class InMemoryFormSessionRepository implements FormSessionRepository {
    private final Map<String, FormSession> sessions = new ConcurrentHashMap<>();

    @Override
    public void save(FormSession session) {
        sessions.put(session.token(), session);
    }

    @Override
    public Optional<FormSession> find(String token) {
        return Optional.ofNullable(sessions.get(token));
    }

    @Override
    public boolean remove(String token) {
        return sessions.remove(token) != null;
    }

    @Override
    public void removeExpired(Instant now) {
        sessions.values().removeIf(s -> s.isExpired(now));
    }

    int size() {
        return sessions.size();
    }
}
