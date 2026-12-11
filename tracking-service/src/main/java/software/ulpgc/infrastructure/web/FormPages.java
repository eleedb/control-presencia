package software.ulpgc.infrastructure.web;

import software.ulpgc.architecture.model.FormSession;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.infrastructure.web.PageLayout.Theme;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

import static software.ulpgc.infrastructure.web.PageLayout.escape;
import static software.ulpgc.infrastructure.web.PageLayout.page;

/**
 * Content of each page of the clock-in form. It only builds HTML from the data it receives:
 * it knows nothing about HTTP or the use cases. All variable text is escaped.
 */
final class FormPages {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private FormPages() {
    }

    static String home() {
        return page("Control de presencia", Theme.NEUTRAL,
                "<p>Escanea el código QR de <b>entrada</b> o de <b>salida</b> que aparece en el terminal del edificio.</p>");
    }

    static String form(FormSession session, String employeeId, String error, Instant now) {
        boolean in = session.type() == TrackingEvent.Type.IN;
        long seconds = Math.max(0, Duration.between(now, session.expiresAt()).toSeconds());
        return page(in ? "Fichar entrada" : "Fichar salida", in ? Theme.IN : Theme.OUT, """
                <p>Edificio: <b>%s</b></p>
                %s
                <form method="post" action="%s" autocomplete="off">
                  <input type="hidden" name="token" value="%s">
                  <label for="employeeId">Identificador de empleado</label>
                  <input id="employeeId" name="employeeId" value="%s" required autofocus autocapitalize="characters">
                  <label for="pin">PIN</label>
                  <input id="pin" name="pin" type="password" inputmode="numeric" pattern="[0-9]*" required>
                  <button type="submit">Confirmar %s</button>
                </form>
                <p class="muted">Este formulario caduca en <span id="left">%d</span> s.</p>
                <script>
                  let s = %d; const el = document.getElementById('left');
                  setInterval(() => { s = Math.max(0, s - 1); el.textContent = s; }, 1000);
                </script>
                """.formatted(escape(session.building().name()),
                error == null ? "" : "<p class='alert'>" + escape(error) + "</p>",
                WebFormServer.PATH, escape(session.token()), escape(employeeId), in ? "entrada" : "salida", seconds, seconds));
    }

    static String registered(TrackingEvent event) {
        boolean in = event.type() == TrackingEvent.Type.IN;
        return page(in ? "Entrada registrada" : "Salida registrada", in ? Theme.IN : Theme.OUT,
                "<p class='big'>" + (in ? "¡Bienvenido/a, " : "¡Hasta pronto, ") + escape(event.employee().fullName()) + "!</p>"
                        + "<p>" + (in ? "Entrada" : "Salida") + " en <b>" + escape(event.building().name()) + "</b> a las <b>"
                        + TIME.format(event.ts()) + "</b>.</p>"
                        + "<p class='muted'>Ya puedes cerrar esta página.</p>");
    }

    static String error(String title, String message) {
        return page(title, Theme.ERROR, "<p>" + escape(message) + "</p>");
    }

    static String unavailable() {
        return error("Servicio no disponible",
                "No se ha podido contactar con los servicios del sistema. Inténtalo de nuevo en unos segundos.");
    }
}
