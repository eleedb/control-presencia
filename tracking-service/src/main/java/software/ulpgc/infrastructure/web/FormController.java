package software.ulpgc.infrastructure.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.architecture.domain.FormSessions;
import software.ulpgc.architecture.domain.OpenFormUseCase;
import software.ulpgc.architecture.domain.RegisterPresenceUseCase;
import software.ulpgc.architecture.domain.RegistrationException;
import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.common.error.ServiceUnavailableException;

import java.time.Clock;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Turns the form data into use case calls and chooses which page to show
 * depending on the result. It knows nothing about HTTP ({@link WebFormServer}) or HTML ({@link FormPages}).
 */
class FormController {
    private static final Logger log = LoggerFactory.getLogger(FormController.class);

    private final OpenFormUseCase openForm;
    private final RegisterPresenceUseCase registerPresence;
    private final FormSessions sessions;
    private final Clock clock;

    FormController(OpenFormUseCase openForm, RegisterPresenceUseCase registerPresence, FormSessions sessions, Clock clock) {
        this.openForm = openForm;
        this.registerPresence = registerPresence;
        this.sessions = sessions;
        this.clock = clock;
    }

    /** The employee scanned the QR: if the code is valid the form is shown. */
    Page showForm(Map<String, String> query) {
        return safely(() -> {
            try {
                FormSession session = openForm.openForm(query.get("b"), parseType(query.get("t")), query.get("c"));
                return new Page(200, FormPages.form(session, "", null, clock.instant()));
            } catch (RegistrationException e) {
                return new Page(410, FormPages.error("Código no válido", e.getMessage()));
            }
        });
    }

    /** The employee sent their id and PIN. */
    Page submit(Map<String, String> form) {
        String token = form.get("token");
        String employeeId = form.getOrDefault("employeeId", "");
        return safely(() -> {
            try {
                return new Page(200, FormPages.registered(registerPresence.register(token, employeeId, form.get("pin"))));
            } catch (RegistrationException e) {
                if (!e.retryable()) return new Page(410, FormPages.error("No se pudo fichar", e.getMessage()));
                return retry(token, employeeId, e.getMessage());
            }
        });
    }

    /** Shows the form again with the error, if the session is still open. */
    private Page retry(String token, String employeeId, String error) {
        try {
            return new Page(400, FormPages.form(sessions.find(token), employeeId, error, clock.instant()));
        } catch (RegistrationException expired) {
            return new Page(410, FormPages.error("Formulario caducado", expired.getMessage()));
        }
    }

    /** If a service of the system does not answer, a "try again later" page is shown. */
    private static Page safely(Supplier<Page> action) {
        try {
            return action.get();
        } catch (ServiceUnavailableException e) {
            log.warn("Servicio no disponible atendiendo el formulario: {}", e.getMessage());
            return new Page(503, FormPages.unavailable());
        }
    }

    private static TrackingEvent.Type parseType(String value) {
        if ("IN".equalsIgnoreCase(value)) return TrackingEvent.Type.IN;
        if ("OUT".equalsIgnoreCase(value)) return TrackingEvent.Type.OUT;
        return null;
    }
}
