package software.ulpgc.infrastructure.session;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.model.TrackingEvent;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryFormSessionRepositoryTest {
    private static final Instant NOW = Instant.parse("2026-11-30T08:00:00Z");
    private final InMemoryFormSessionRepository repository = new InMemoryFormSessionRepository();

    @Test
    void una_sesion_solo_se_puede_quitar_una_vez() {
        repository.save(session("a", NOW.plusSeconds(60)));
        assertTrue(repository.find("a").isPresent());
        assertTrue(repository.remove("a"));
        assertFalse(repository.remove("a"));
    }

    @Test
    void se_borran_solo_las_caducadas() {
        repository.save(session("old", NOW.minusSeconds(1)));
        repository.save(session("new", NOW.plusSeconds(60)));
        repository.removeExpired(NOW);
        assertEquals(1, repository.size());
        assertTrue(repository.find("new").isPresent());
    }

    @Test
    void los_tokens_son_distintos_y_de_32_caracteres_hexadecimales() {
        SecureTokenGenerator tokens = new SecureTokenGenerator();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            String token = tokens.next();
            assertTrue(token.matches("[0-9a-f]{32}"));
            assertTrue(seen.add(token));
        }
    }

    private static FormSession session(String token, Instant expiresAt) {
        return new FormSession(token, new Building("B1", "Informática"), TrackingEvent.Type.IN, expiresAt);
    }
}
