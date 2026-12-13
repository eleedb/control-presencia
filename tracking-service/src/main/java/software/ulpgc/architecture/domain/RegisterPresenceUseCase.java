package software.ulpgc.architecture.domain;

import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.out.EmployeeDirectory;
import software.ulpgc.architecture.ports.out.EventPublisher;
import software.ulpgc.architecture.ports.out.EventPublisher.PublicationException;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

/**
 * Second step of clocking in, after {@link OpenFormUseCase}: the employee sends their id and PIN.
 * They are checked with the employee-service, which also says whether the record is valid, and the {@link TrackingEvent} is published.
 */
public class RegisterPresenceUseCase {
    public static final int MAX_FAILED_ATTEMPTS = 5;

    private final EmployeeDirectory employees;
    private final EventPublisher publisher;
    private final FormSessions sessions;
    private final Clock clock;

    public RegisterPresenceUseCase(EmployeeDirectory employees, EventPublisher publisher, FormSessions sessions, Clock clock) {
        this.employees = employees;
        this.publisher = publisher;
        this.sessions = sessions;
        this.clock = clock;
    }

    public TrackingEvent register(String token, String employeeId, String pin) {
        FormSession session = sessions.find(token);
        if (isBlank(employeeId) || isBlank(pin))
            throw new RegistrationException("Introduce tu identificador y tu PIN.", true);
        Optional<Employee> employee = employees.authenticate(employeeId.trim(), pin.trim());
        Instant now = clock.instant();

        if (employee.isEmpty()) rejectFailedAttempt(session);
        TrackingEvent event = new TrackingEvent(now, session.building(), employee.get(), session.type());
        employees.rejectionOf(event).ifPresent(reason -> reject(session, reason));

        publishOnce(session, event);
        return event;
    }

    /** The record is not valid (for example, there is already an open entry): sending the form again would not help. */
    private void reject(FormSession session, String reason) {
        sessions.remove(session);
        throw new RegistrationException(reason, false);
    }

    /** Counts the failed attempt and always throws: the form stays open until it runs out of attempts. */
    private void rejectFailedAttempt(FormSession session) {
        FormSession failed = session.withFailedAttempt();
        if (failed.failedAttempts() >= MAX_FAILED_ATTEMPTS) {
            sessions.remove(session);
            throw new RegistrationException("Demasiados intentos fallidos. Vuelve a escanear el código QR.", false);
        }
        sessions.update(failed);
        throw new RegistrationException("Identificador o PIN incorrectos.", true);
    }

    /**
     * Uses up the session before publishing, so the same form cannot be used to clock in twice,
     * and gives it back if publishing fails, so the employee can retry.
     */
    private void publishOnce(FormSession session, TrackingEvent event) {
        if (!sessions.remove(session))
            throw new RegistrationException("Este formulario ya se ha utilizado.", false);
        try {
            publisher.publish(event);
        } catch (PublicationException e) {
            sessions.update(session);
            throw new RegistrationException("No se pudo registrar el fichaje (servicio no disponible). Inténtalo de nuevo.", true);
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
