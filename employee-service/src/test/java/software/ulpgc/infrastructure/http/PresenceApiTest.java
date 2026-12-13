package software.ulpgc.infrastructure.http;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.architecture.domain.control.*;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.model.*;
import software.ulpgc.architecture.model.ScoreReport.Presence;
import software.ulpgc.architecture.model.ScoreReport.Status;
import software.ulpgc.architecture.model.schedule.*;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;
import software.ulpgc.common.http.RestClient;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.infrastructure.persistence.*;

import java.io.IOException;
import java.nio.file.Path;
import java.time.*;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Incidents, presence, hours, checks and change log end to end. Base schedule 8-14; it is Friday at 10:00. */
class PresenceApiTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);
    private static final LocalDate FRIDAY = MONDAY.plusDays(4);

    @TempDir
    Path dir;

    private final RestServer server = new RestServer(0);
    private final Clock clock = Clock.fixed(FRIDAY.atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private RestClient client;
    private SqliteAttendanceRepository attendance;
    private SqliteScheduleRepository schedules;
    private SqliteScheduleAssignmentRepository assignments;
    private ScoreBoard scoreBoard;
    private ChangeLog changes;

    @BeforeEach
    void start() throws IOException {
        var db = EmployeeSchema.open(dir.resolve("employees.db").toString());
        var employees = new SqliteEmployeeRepository(db);
        var incidents = new SqliteIncidentRepository(db);
        attendance = new SqliteAttendanceRepository(db);
        schedules = new SqliteScheduleRepository(db);
        assignments = new SqliteScheduleAssignmentRepository(db);
        changes = new ChangeLog(new SqliteChangeRepository(db), clock);
        var planner = new WorkPlanner(assignments, schedules, new SqliteEmployeeGroupRepository(db), incidents, new WeekdayCalendar());
        scoreBoard = new ScoreBoard(employees, attendance, planner, ScoreCalculator.standard(ScoringPolicy.standard(), ZoneOffset.UTC), clock);
        new ScheduleApi(null, null, null, new IncidentCatalog(incidents, employees)).register(server);
        new EmployeeApi(null, null, null, new AttendanceRegistry(employees, attendance, planner, clock), scoreBoard, changes,
                ScoringPolicy.standard()).register(server);
        server.start();
        client = new RestClient("http://localhost:" + server.port());
        employees.save(new Employee("E1", "Ana", "", "", null, null, MONDAY, true));
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void las_vacaciones_justificadas_no_son_falta_ni_rompen_la_racha() {
        stay(MONDAY, 8, 14);
        wholeDays(Incident.Type.HOLIDAYS, true, MONDAY.plusDays(1), MONDAY.plusDays(3));
        stay(FRIDAY, 8, null);

        ScoreReport score = scoreBoard.score("E1");
        assertEquals(0, score.stats().absences());
        assertEquals(2, score.currentStreak());
        ScoreReport.Day tuesday = score.days().get(3);
        assertEquals(Status.JUSTIFIED, tuesday.status());
        assertEquals(0, tuesday.points());
        assertEquals(List.of("Justificado: Vacaciones"), tuesday.events());
    }

    @Test
    void una_incidencia_no_justificada_sigue_siendo_falta() {
        wholeDays(Incident.Type.OTHER, false, MONDAY, MONDAY);
        assertEquals(4, scoreBoard.score("E1").stats().absences());
    }

    @Test
    void un_permiso_por_horas_solo_excusa_esas_horas() {
        incident(Incident.Type.PERMIT, true, MONDAY.atTime(8, 0), MONDAY.atTime(10, 0));
        stay(MONDAY, 10, 14);
        ScoreReport.Day monday = scoreBoard.score("E1").days().getLast();
        assertEquals(15, monday.points());
        assertEquals(Status.ON_TIME, monday.status());
        assertEquals(240, monday.expectedMinutes());
        assertEquals("Justificado: Permiso", monday.events().getLast());
    }

    @Test
    void las_vacaciones_excusan_enteros_los_turnos_de_noche_que_empiezan_esos_dias() {
        Shift night = new Shift("N", "", List.of(new TimeSlot(LocalTime.of(22, 0), LocalTime.of(6, 0))));
        schedules.save(new Schedule("N", "Noches", Schedule.Type.ROTATING, List.of(night), List.of("N")));
        assignments.save(new ScheduleAssignment("1", "N", Assignee.employee("E1"), MONDAY, null));
        attendance.addEntry(record(MONDAY.atTime(22, 0), AttendanceRecord.Type.IN));
        attendance.addExit(1, record(MONDAY.plusDays(1).atTime(6, 0), AttendanceRecord.Type.OUT));
        wholeDays(Incident.Type.HOLIDAYS, true, MONDAY.plusDays(1), FRIDAY);

        ScoreReport score = scoreBoard.score("E1");
        assertEquals(0, score.stats().absences());
        assertEquals(15, score.points());
        assertEquals(480, score.stats().expectedMinutes());
    }

    @Test
    void presencia_y_horas_por_persona_y_periodo() {
        stay(MONDAY, 8, 15);                        // present, 7 h of 6
        stay(MONDAY.plusDays(1), 8, null);          // forgotten exit
        // Wednesday and Thursday: absent
        stay(FRIDAY, 9, null);                      // still at work: 1 h of 2

        PresenceReport week = presence(MONDAY, FRIDAY);
        assertEquals(List.of(Presence.PRESENT, Presence.ABSENT, Presence.ABSENT, Presence.PENDING_EXIT, Presence.PRESENT),
                week.days().stream().map(ScoreReport.Day::presence).toList());
        assertEquals(List.of(2, 2, 1), List.of(week.present(), week.absent(), week.pendingExit()));
        assertEquals(8 * 60, week.workedMinutes());
        assertEquals(26 * 60, week.expectedMinutes());

        PresenceReport monday = presence(MONDAY, MONDAY);
        assertEquals(7 * 60, monday.workedMinutes());
        assertEquals(6 * 60, monday.expectedMinutes());
    }

    @Test
    void consultar_o_anotar_fuera_de_periodo_es_un_error() {
        assertThrows(InvalidDataException.class, () -> presence(MONDAY.minusDays(9), MONDAY.minusDays(1)));
        assertThrows(InvalidDataException.class, () -> presence(FRIDAY.plusDays(1), FRIDAY.plusDays(2)));
        assertThrows(InvalidDataException.class, () -> presence(FRIDAY, MONDAY));
        assertThrows(InvalidDataException.class, () -> client.get("/employees/E1/presence", PresenceReport.class));
        assertThrows(InvalidDataException.class, () -> wholeDays(Incident.Type.HOLIDAYS, true, MONDAY.minusDays(3), MONDAY.minusDays(1)));
        assertThrows(NotFoundException.class, () -> client.get("/employees/X/presence?from=2026-11-02&to=2026-11-03", PresenceReport.class));
    }

    @Test
    void crea_modifica_y_borra_incidencias() {
        Incident created = incident(Incident.Type.OTHER, false, MONDAY.atTime(8, 0), MONDAY.atTime(9, 0));
        Incident justified = new Incident(created.id(), "E1", Incident.Type.PERMIT, true, created.start(), created.end(), "Médico");
        client.put("/incidents/" + created.id(), justified, Incident.class);
        assertArrayEquals(new Incident[]{justified}, client.<Incident[]>get("/incidents", Incident[].class));
        client.delete("/incidents/" + created.id());
        assertThrows(NotFoundException.class, () -> client.delete("/incidents/" + created.id()));
    }

    @Test
    void el_tracking_service_puede_preguntar_antes_de_publicar() {
        assertTrue(check("IN").get("accepted").getAsBoolean());
        assertEquals("No tienes ninguna entrada abierta. Ficha primero la entrada.", check("OUT").get("message").getAsString());
        stay(FRIDAY, 9, null);
        assertFalse(check("IN").get("accepted").getAsBoolean());
        assertTrue(check("IN").get("message").getAsString().startsWith("Ya tienes una entrada abierta desde las 09:00"));
        assertTrue(check("OUT").get("accepted").getAsBoolean());
    }

    @Test
    void los_cambios_de_un_horario_se_consultan_del_mas_reciente_al_mas_antiguo() {
        var catalog = new ScheduleCatalog(schedules, assignments, changes);
        Shift shift = new Shift("M", "Mañana", List.of(new TimeSlot(LocalTime.of(8, 0), LocalTime.of(14, 0))));
        catalog.create(new Schedule("H", "Uno", Schedule.Type.ROTATING, List.of(shift), List.of("M")));
        catalog.update("H", new Schedule("H", "Uno", Schedule.Type.ROTATING, List.of(shift), List.of("M", "-")));
        Change[] log = client.get("/changes", Change[].class);
        assertEquals(2, log.length);
        assertEquals("Uno: M 08:00-14:00; días M → Uno: M 08:00-14:00; días M -", log[0].details());
        assertEquals(clock.instant(), log[0].ts());
        assertEquals(Change.Action.CREATED, log[1].action());
    }

    private JsonObject check(String type) {
        return client.post("/employees/E1/attendance/check", Map.of("type", type, "ts", clock.instant()), JsonObject.class);
    }

    private PresenceReport presence(LocalDate from, LocalDate to) {
        return client.get("/employees/E1/presence?from=" + from + "&to=" + to, PresenceReport.class);
    }

    private void wholeDays(Incident.Type type, boolean justified, LocalDate first, LocalDate last) {
        incident(type, justified, first.atStartOfDay(), last.plusDays(1).atStartOfDay());
    }

    private Incident incident(Incident.Type type, boolean justified, LocalDateTime start, LocalDateTime end) {
        return client.post("/incidents", new Incident(null, "E1", type, justified, start, end, ""), Incident.class);
    }

    private void stay(LocalDate date, int in, Integer out) {
        attendance.addEntry(record(date.atTime(in, 0), AttendanceRecord.Type.IN));
        if (out != null)
            attendance.addExit(attendance.findOpenEntry("E1").orElseThrow(), record(date.atTime(out, 0), AttendanceRecord.Type.OUT));
    }

    private static AttendanceRecord record(LocalDateTime moment, AttendanceRecord.Type type) {
        return new AttendanceRecord("E1", "B1", "", moment.toInstant(ZoneOffset.UTC), type);
    }
}
