package software.ulpgc.architecture.domain;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.out.BuildingDirectory;
import software.ulpgc.architecture.ports.out.TokenGenerator;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * First step of clocking in: the employee scans the QR. It checks that the code has not expired
 * and that the building is valid (building-service), and opens a form session.
 * The second step is {@link RegisterPresenceUseCase}.
 */
public class OpenFormUseCase {
    private final AttendanceCodeGenerator codes;
    private final BuildingDirectory buildings;
    private final FormSessions sessions;
    private final TokenGenerator tokens;
    private final Duration formDuration;
    private final Clock clock;

    public OpenFormUseCase(AttendanceCodeGenerator codes, BuildingDirectory buildings, FormSessions sessions,
                           TokenGenerator tokens, Duration formDuration, Clock clock) {
        this.codes = codes;
        this.buildings = buildings;
        this.sessions = sessions;
        this.tokens = tokens;
        this.formDuration = formDuration;
        this.clock = clock;
    }

    public FormSession openForm(String buildingId, TrackingEvent.Type type, String code) {
        Instant now = clock.instant();
        if (buildingId == null || type == null || !codes.isValid(code, buildingId, type, now))
            throw new RegistrationException("El código QR ha caducado o no es válido. Vuelve a escanearlo.", false);

        Building building = enabledBuilding(buildingId);
        FormSession session = new FormSession(tokens.next(), building, type, now.plus(formDuration));
        sessions.add(session);
        return session;
    }

    private Building enabledBuilding(String buildingId) {
        return buildings.validate(buildingId)
                .orElseThrow(() -> new RegistrationException("El edificio " + buildingId + " no está habilitado para fichar.", false));
    }
}
