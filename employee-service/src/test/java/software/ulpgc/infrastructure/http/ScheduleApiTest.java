package software.ulpgc.infrastructure.http;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.domain.control.ChangeLog;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.architecture.model.schedule.TimeSlot;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;
import software.ulpgc.common.http.RestClient;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.infrastructure.SampleSchedules;
import software.ulpgc.infrastructure.persistence.EmployeeSchema;
import software.ulpgc.infrastructure.persistence.SqliteChangeRepository;
import software.ulpgc.infrastructure.persistence.SqliteScheduleAssignmentRepository;
import software.ulpgc.infrastructure.persistence.SqliteScheduleRepository;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests the schedules end to end: HTTP + JSON + use cases + SQLite. */
class ScheduleApiTest {
    @TempDir
    Path dir;

    private final RestServer server = new RestServer(0);
    private RestClient client;
    private ScheduleCatalog catalog;
    private final Schedule nights = new Schedule("N1", "Noches", Schedule.Type.ROTATING,
            List.of(new Shift("N", "Noche", List.of(
                    new TimeSlot(LocalTime.of(22, 0), LocalTime.of(2, 0)),
                    new TimeSlot(LocalTime.of(3, 0), LocalTime.of(6, 0))))),
            List.of("N", "N", "-"));

    @BeforeEach
    void start() throws IOException {
        var db = EmployeeSchema.open(dir.resolve("employees.db").toString());
        catalog = new ScheduleCatalog(new SqliteScheduleRepository(db), new SqliteScheduleAssignmentRepository(db),
                new ChangeLog(new SqliteChangeRepository(db), Clock.systemUTC()));
        new ScheduleApi(catalog, null, null, null).register(server);
        server.start();
        client = new RestClient("http://localhost:" + server.port());
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void crea_lee_actualiza_y_borra_un_horario() {
        assertEquals(nights, client.post("/schedules", nights, Schedule.class));
        assertEquals(nights, client.<Schedule[]>get("/schedules", Schedule[].class)[0]);

        Schedule changed = new Schedule("N1", "Noches 2", Schedule.Type.ROTATING, nights.shifts(), List.of("N", "-"));
        client.put("/schedules/N1", changed, Schedule.class);
        assertArrayEquals(new Schedule[]{changed}, client.<Schedule[]>get("/schedules", Schedule[].class));

        client.delete("/schedules/N1");
        assertThrows(NotFoundException.class, () -> client.delete("/schedules/N1"));
    }

    @Test
    void los_horarios_de_ejemplo_se_crean_una_sola_vez() {
        SampleSchedules.create(catalog);
        SampleSchedules.create(catalog);
        assertEquals(List.of("HOSPITAL", "HOSPITAL-NOCHES", "OFICINA", "RESTAURANTE"),
                catalog.list().stream().map(Schedule::id).sorted().toList());
    }

    @Test
    void errores_de_validacion_y_conflicto() {
        client.post("/schedules", nights, Schedule.class);
        assertThrows(ConflictException.class, () -> client.post("/schedules", nights, Schedule.class));
        InvalidDataException error = assertThrows(InvalidDataException.class, () -> client.post("/schedules",
                Map.of("id", "X", "name", "X", "type", "WEEKLY", "shifts", nights.shifts(), "days", List.of("N")), JsonObject.class));
        assertEquals("Un horario semanal debe tener 7 días, de lunes a domingo", error.getMessage());
        assertThrows(NotFoundException.class, () -> client.delete("/schedules/X"));
    }
}
