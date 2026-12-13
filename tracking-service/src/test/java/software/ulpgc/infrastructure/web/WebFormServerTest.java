package software.ulpgc.infrastructure.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.AttendanceCodeGenerator;
import software.ulpgc.architecture.domain.FormSessions;
import software.ulpgc.architecture.domain.OpenFormUseCase;
import software.ulpgc.architecture.domain.RegisterPresenceUseCase;
import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.TrackingEvent;
import software.ulpgc.architecture.ports.out.BuildingDirectory;
import software.ulpgc.architecture.ports.out.EmployeeDirectory;
import software.ulpgc.common.error.ServiceUnavailableException;
import software.ulpgc.infrastructure.session.InMemoryFormSessionRepository;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Tests the form over real HTTP: status codes and page content. */
class WebFormServerTest {
    private final Clock clock = Clock.systemUTC();
    private final AttendanceCodeGenerator codes = new AttendanceCodeGenerator("secreto", Duration.ofSeconds(30));
    private boolean buildingServiceDown;
    private final BuildingDirectory buildings = new BuildingDirectory() {
        public Optional<Building> validate(String id) {
            if (buildingServiceDown) throw new ServiceUnavailableException("caído", null);
            return Optional.of(new Building(id, "Edificio <" + id + ">"));
        }

        public List<Building> activeBuildings() {
            return List.of();
        }
    };
    private final EmployeeDirectory employees = new EmployeeDirectory() {
        public Optional<Employee> authenticate(String id, String pin) {
            return pin.equals("1234") ? Optional.of(new Employee(id, "Elena", "García")) : Optional.empty();
        }

        public Optional<String> rejectionOf(TrackingEvent event) {
            return event.employee().id().equals("E002") ? Optional.of("Ya tienes una entrada abierta") : Optional.empty();
        }
    };
    private WebFormServer server;
    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void start() throws IOException {
        FormSessions sessions = new FormSessions(new InMemoryFormSessionRepository(), clock);
        OpenFormUseCase openForm = new OpenFormUseCase(codes, buildings, sessions, () -> "tok123", Duration.ofMinutes(3), clock);
        RegisterPresenceUseCase registerPresence = new RegisterPresenceUseCase(
                employees, event -> { }, sessions, clock);
        server = new WebFormServer(openForm, registerPresence, sessions, 0, clock);
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void flujo_completo_escanear_y_fichar() throws Exception {
        HttpResponse<String> form = get("/fichar?b=B1&t=IN&c=" + codes.current("B1", TrackingEvent.Type.IN, clock.instant()).code());
        assertEquals(200, form.statusCode());
        assertTrue(form.body().contains("Edificio &lt;B1&gt;"), "el nombre del edificio se escapa");
        String token = tokenOf(form.body());

        HttpResponse<String> wrong = post("token=" + token + "&employeeId=E001&pin=0000");
        assertEquals(400, wrong.statusCode());
        assertTrue(wrong.body().contains("incorrectos"));

        HttpResponse<String> ok = post("token=" + token + "&employeeId=E001&pin=1234");
        assertEquals(200, ok.statusCode());
        assertTrue(ok.body().contains("Bienvenido/a, Elena García"));

        assertEquals(410, post("token=" + token + "&employeeId=E001&pin=1234").statusCode());
    }

    @Test
    void un_fichaje_rechazado_muestra_el_motivo() throws Exception {
        String token = tokenOf(get("/fichar?b=B1&t=IN&c=" + codes.current("B1", TrackingEvent.Type.IN, clock.instant()).code()).body());
        HttpResponse<String> response = post("token=" + token + "&employeeId=E002&pin=1234");
        assertEquals(410, response.statusCode());
        assertTrue(response.body().contains("No se pudo fichar"));
        assertTrue(response.body().contains("Ya tienes una entrada abierta"));
    }

    @Test
    void codigo_no_valido_es_410() throws Exception {
        assertEquals(410, get("/fichar?b=B1&t=IN&c=000000").statusCode());
        assertEquals(410, get("/fichar").statusCode());
    }

    @Test
    void si_un_servicio_no_responde_se_muestra_503() throws Exception {
        buildingServiceDown = true;
        HttpResponse<String> response = get("/fichar?b=B1&t=IN&c=" + codes.current("B1", TrackingEvent.Type.IN, clock.instant()).code());
        assertEquals(503, response.statusCode());
        assertTrue(response.body().contains("Servicio no disponible"));
    }

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String form) throws Exception {
        return http.send(HttpRequest.newBuilder(uri(WebFormServer.PATH))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + server.port() + path);
    }

    private static String tokenOf(String html) {
        Matcher m = Pattern.compile("name=\"token\" value=\"([^\"]+)\"").matcher(html);
        assertTrue(m.find());
        return m.group(1);
    }
}
