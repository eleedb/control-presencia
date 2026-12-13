package software.ulpgc.infrastructure.http;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.control.AttendanceHistory;
import software.ulpgc.architecture.domain.control.ScoreBoard;
import software.ulpgc.architecture.domain.control.EmployeeAuthenticator;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.PinCredentials;
import software.ulpgc.architecture.control.InMemoryChanges;
import software.ulpgc.architecture.control.InMemoryStore;
import software.ulpgc.architecture.domain.control.ChangeLog;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;
import software.ulpgc.common.http.RestClient;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.infrastructure.crypto.Sha256PinHasher;

import java.io.IOException;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests the API end to end (HTTP + JSON + use cases) with in-memory repositories. */
class EmployeeApiTest {
    private final RestServer server = new RestServer(0);
    private RestClient client;

    @BeforeEach
    void start() throws IOException {
        InMemoryStore store = new InMemoryStore();
        Clock clock = Clock.systemUTC();
        PinCredentials pins = new PinCredentials(store, new Sha256PinHasher());
        EmployeeDirectory directory = new EmployeeDirectory(store, pins, store, new ChangeLog(new InMemoryChanges(), clock), clock);
        ScoreBoard scoreBoard = new ScoreBoard(store, store,
                ScoreCalculator.standard(ScoringPolicy.standard(), new WeekdayCalendar(), ZoneOffset.UTC), clock);
        new EmployeeApi(directory, new EmployeeAuthenticator(store, pins), new AttendanceHistory(store, store), scoreBoard, null, ScoringPolicy.standard()).register(server);
        server.start();
        client = new RestClient("http://localhost:" + server.port());
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void alta_autenticacion_y_borrado() {
        JsonObject created = client.post("/employees", Map.of("id", "E1", "name", "Ana", "pin", "1234",
                "startTime", "08:00", "endTime", "14:00"), JsonObject.class);
        assertEquals("E1", created.get("id").getAsString());
        assertFalse(created.has("pin"), "la respuesta no debe incluir el PIN");

        JsonObject ok = client.post("/employees/E1/authenticate", Map.of("pin", "1234"), JsonObject.class);
        assertTrue(ok.get("valid").getAsBoolean());
        JsonObject wrong = client.post("/employees/E1/authenticate", Map.of("pin", "9999"), JsonObject.class);
        assertFalse(wrong.get("valid").getAsBoolean());

        client.delete("/employees/E1");
        assertThrows(NotFoundException.class, () -> client.get("/employees/E1", JsonObject.class));
    }

    @Test
    void errores_de_validacion_y_conflicto() {
        assertThrows(InvalidDataException.class, () -> client.post("/employees", Map.of("id", "E1", "name", "Ana", "pin", "1"), JsonObject.class));
        assertThrows(InvalidDataException.class, () -> client.post("/employees", Map.of("id", "E1", "name", "Ana", "pin", "1234", "startTime", "8h"), JsonObject.class));
        client.post("/employees", Map.of("id", "E1", "name", "Ana", "pin", "1234"), JsonObject.class);
        assertThrows(ConflictException.class, () -> client.post("/employees", Map.of("id", "E1", "name", "Ana", "pin", "1234"), JsonObject.class));
    }

    @Test
    void publica_las_reglas_de_puntos() {
        JsonObject scoring = client.get("/scoring", JsonObject.class);
        assertEquals(10, scoring.getAsJsonObject("policy").get("pointsPerHour").getAsInt());
        assertEquals("PT5M", scoring.getAsJsonObject("policy").get("tolerance").getAsString());
        assertEquals("Bronce", scoring.getAsJsonArray("levels").get(0).getAsJsonObject().get("label").getAsString());
    }
}
