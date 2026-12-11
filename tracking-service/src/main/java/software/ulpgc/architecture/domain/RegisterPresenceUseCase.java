package software.ulpgc.architecture.domain;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.out.*;
import software.ulpgc.architecture.ports.out.EventPublisher.PublicationException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Clock-in use case:
 * <ol>
 * <li>{@link #openForm}: the employee scans the QR. It checks that the code has not expired
 *     and that the building is valid (building-service), and opens a form session.</li>
 * <li>{@link #register}: the employee sends their id and PIN. They are checked with the employee-service
 *     and the {@link TrackingEvent} is published.</li>
 * </ol>
 * Where sessions are stored and how their tokens are generated are details decided by the ports.
 * <p>
 * Every operation follows the input-process-output pattern: first it reads everything it needs (parameters,
 * clock and query ports), then it decides without side effects, and finally it writes (sessions and publication).
 */
public class RegisterPresenceUseCase {
    public static final int MAX_FAILED_ATTEMPTS = 5;

    private final AttendanceCodeGenerator codes;
    private final BuildingDirectory buildings;
    private final EmployeeDirectory employees;
    private final EventPublisher publisher;
    private final FormSessionRepository sessions;
    private final TokenGenerator tokens;
    private final Duration formDuration;
    private final Clock clock;

    public RegisterPresenceUseCase(AttendanceCodeGenerator codes, BuildingDirectory buildings,
                                   EmployeeDirectory employees, EventPublisher publisher,
                                   FormSessionRepository sessions, TokenGenerator tokens,
                                   Duration formDuration, Clock clock) {
        this.codes = codes;
        this.buildings = buildings;
        this.employees = employees;
        this.publisher = publisher;
        this.sessions = sessions;
        this.tokens = tokens;
        this.formDuration = formDuration;
        this.clock = clock;
    }

    public FormSession openForm(String buildingId, TrackingEvent.Type type, String code) {
        // Input: the request is validated before looking up the building
        Instant now = clock.instant();
        if (buildingId == null || type == null || !codes.isValid(code, buildingId, type, now))
            throw new RegistrationException("El código QR ha caducado o no es válido. Vuelve a escanearlo.", false);
        Optional<Building> building = buildings.validate(buildingId);
        String token = tokens.next();

        // Process
        if (building.isEmpty())
            throw new RegistrationException("El edificio " + buildingId + " no está habilitado para fichar.", false);
        FormSession session = new FormSession(token, building.get(), type, now.plus(formDuration));

        // Output
        sessions.removeExpired(now);
        sessions.save(session);
        return session;
    }

    /** The open session with that token, if it is still valid. */
    public FormSession session(String token) {
        // Input
        Optional<FormSession> session = token == null ? Optional.empty() : sessions.find(token);
        Instant now = clock.instant();

        // Process and output
        return session.filter(s -> !s.isExpired(now))
                .orElseThrow(() -> new RegistrationException("El formulario ha caducado. Vuelve a escanear el código QR.", false));
    }

    public TrackingEvent register(String token, String employeeId, String pin) {
        // Input: the form session, the employee's data and their identification
        FormSession session = session(token);
        if (isBlank(employeeId) || isBlank(pin))
            throw new RegistrationException("Introduce tu identificador y tu PIN.", true);
        Optional<Employee> employee = employees.authenticate(employeeId.trim(), pin.trim());
        Instant now = clock.instant();

        // Process: without an identified employee the failed attempt is counted; with one the record is created
        if (employee.isEmpty()) {
            FormSession failed = session.withFailedAttempt();
            if (failed.failedAttempts() >= MAX_FAILED_ATTEMPTS) {
                // Output: too many attempts, the form can no longer be used
                sessions.remove(token);
                throw new RegistrationException("Demasiados intentos fallidos. Vuelve a escanear el código QR.", false);
            }
            // Output: the form stays open with one more failed attempt
            sessions.save(failed);
            throw new RegistrationException("Identificador o PIN incorrectos.", true);
        }
        TrackingEvent event = new TrackingEvent(now, session.building(), employee.get(), session.type());

        // Output
        publishOnce(session, event);
        return event;
    }

    /**
     * Uses up the session before publishing, so the same form cannot be used to clock in twice,
     * and gives it back if publishing fails, so the employee can retry.
     */
    private void publishOnce(FormSession session, TrackingEvent event) {
        if (!sessions.remove(session.token()))
            throw new RegistrationException("Este formulario ya se ha utilizado.", false);
        try {
            publisher.publish(event);
        } catch (PublicationException e) {
            sessions.save(session);
            throw new RegistrationException("No se pudo registrar el fichaje (servicio no disponible). Inténtalo de nuevo.", true);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
