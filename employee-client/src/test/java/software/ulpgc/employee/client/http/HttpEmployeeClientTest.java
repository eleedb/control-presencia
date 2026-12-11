package software.ulpgc.employee.client.http;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import software.ulpgc.common.error.NotFoundException;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.employee.client.model.AttendanceRecord;
import software.ulpgc.employee.client.model.ScoreReport;
import software.ulpgc.employee.client.model.ScoringRules;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.common.http.Response.ok;

/** The client understands the JSON answered by the employee-service (copied here exactly as it is sent). */
class HttpEmployeeClientTest {
    private static final String SCORE = """
            {"employeeId":"E001","fullName":"Elena García","points":30,"level":"Bronce","nextLevel":"Plata",
             "pointsToNextLevel":70,"currentStreak":1,
             "stats":{"workedDays":1,"onTime":1,"lateArrivals":0,"absences":0,"earlyExits":0,"missingExits":0,
                      "extraordinaryDays":0,"overtimeMinutes":90,"extraordinaryMinutes":0},
             "days":[{"date":"2026-11-30","entry":"07:00","exit":"14:30","status":"ON_TIME","points":30,
                      "events":["Entrada puntual (+10)"]}]}""";
    private static final String SCORING = """
            {"policy":{"tolerance":"PT5M","onTimeEntry":10,"fullDayExit":5,"missingExit":-3,"absence":-20,
                       "pointsPerHour":10,"extraordinaryPointsPerHour":20,"streakLength":5,"streakBonus":20},
             "levels":[{"label":"Bronce","minPoints":0},{"label":"Plata","minPoints":100}]}""";

    private final RestServer server = new RestServer(0);
    private HttpEmployeeClient client;

    @BeforeEach
    void start() throws IOException {
        server.get("/employees/{id}/score", r -> {
                  if (!r.param("id").equals("E001")) throw new NotFoundException("Empleado no encontrado");
                  return ok(JsonParser.parseString(SCORE));
              })
              .get("/employees/{id}/attendance", r -> ok(List.of(Map.of("employeeId", "E001", "buildingId", "B1",
                      "buildingName", "Informática", "ts", "2026-11-30T07:00:00Z", "type", "IN"))))
              .post("/employees/{id}/authenticate", r -> ok(r.body().contains("1234")
                      ? Map.of("valid", true, "employee", Map.of("id", "E001", "name", "Elena", "startTime", "08:00"))
                      : Map.of("valid", false)))
              .get("/scoring", r -> ok(JsonParser.parseString(SCORING)));
        server.start();
        client = new HttpEmployeeClient("http://localhost:" + server.port());
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void lee_la_puntuacion_con_sus_tipos() {
        ScoreReport report = client.score("E001");
        assertEquals(30, report.points());
        assertEquals(90, report.stats().overtimeMinutes());
        ScoreReport.Day day = report.days().getFirst();
        assertEquals(ScoreReport.Status.ON_TIME, day.status());
        assertEquals(LocalTime.of(7, 0), day.entry());
        assertThrows(NotFoundException.class, () -> client.score("E9"));
    }

    @Test
    void lee_el_historial_y_autentica() {
        AttendanceRecord record = client.attendance("E001").getFirst();
        assertEquals(AttendanceRecord.Type.IN, record.type());
        assertEquals(Instant.parse("2026-11-30T07:00:00Z"), record.ts());
        assertEquals(LocalTime.of(8, 0), client.authenticate("E001", "1234").orElseThrow().startTime());
        assertTrue(client.authenticate("E001", "0000").isEmpty());
    }

    @Test
    void lee_las_reglas_de_puntos() {
        ScoringRules rules = client.scoringRules();
        assertEquals(Duration.ofMinutes(5), rules.policy().tolerance());
        assertEquals(20, rules.policy().extraordinaryPointsPerHour());
        assertEquals("Plata", rules.levels().get(1).label());
    }
}
