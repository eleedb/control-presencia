package software.ulpgc.infrastructure.http;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.architecture.domain.control.WorkPlanner;
import software.ulpgc.architecture.domain.control.AssignmentCatalog;
import software.ulpgc.architecture.domain.control.ChangeLog;
import software.ulpgc.architecture.domain.control.GroupCatalog;
import software.ulpgc.architecture.domain.control.ScheduleCatalog;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.domain.control.scoring.WorkPlan;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.schedule.*;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;
import software.ulpgc.common.http.RestClient;
import software.ulpgc.common.http.RestServer;
import software.ulpgc.infrastructure.persistence.*;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Tests groups and assignments end to end (HTTP + use cases + SQLite) and the plan that comes out of them. */
class AssignmentApiTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);

    @TempDir
    Path dir;

    private final RestServer server = new RestServer(0);
    private final Employee ana = new Employee("E1", "Ana", "", "", null, null, MONDAY, true);
    private RestClient client;
    private SqliteEmployeeRepository employees;
    private WorkPlanner planner;

    @BeforeEach
    void start() throws IOException {
        var db = EmployeeSchema.open(dir.resolve("employees.db").toString());
        var schedules = new SqliteScheduleRepository(db);
        var assignments = new SqliteScheduleAssignmentRepository(db);
        var groups = new SqliteEmployeeGroupRepository(db);
        employees = new SqliteEmployeeRepository(db);
        planner = new WorkPlanner(assignments, schedules, groups, new SqliteIncidentRepository(db), new WeekdayCalendar());
        var changes = new ChangeLog(new SqliteChangeRepository(db), java.time.Clock.systemUTC());
        new ScheduleApi(new ScheduleCatalog(schedules, assignments, changes), new GroupCatalog(groups, employees, assignments, changes),
                new AssignmentCatalog(assignments, schedules, employees, groups, changes), null).register(server);
        server.start();
        client = new RestClient("http://localhost:" + server.port());

        employees.save(ana);
        employees.save(new Employee("E2", "Luis", "", "", null, null, MONDAY, true));
        schedules.save(schedule("TARDE", 15));
        schedules.save(schedule("NOCHE", 22));
        client.post("/groups", new EmployeeGroup("A", "Equipo A", Set.of("E1", "E2")), EmployeeGroup.class);
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    @Test
    void la_asignacion_personal_manda_sobre_la_del_grupo_y_esta_sobre_el_horario_base() {
        assign("TARDE", Assignee.group("A"), MONDAY.plusDays(1), null);
        assign("NOCHE", Assignee.employee("E1"), MONDAY.plusDays(2), MONDAY.plusDays(2));

        WorkPlan plan = planner.planOf(ana);
        assertEquals("BASE", plan.shiftOn(MONDAY).orElseThrow().code());
        assertEquals("TARDE", plan.shiftOn(MONDAY.plusDays(1)).orElseThrow().code());
        assertEquals("NOCHE", plan.shiftOn(MONDAY.plusDays(2)).orElseThrow().code());
        assertEquals("TARDE", plan.shiftOn(MONDAY.plusDays(3)).orElseThrow().code());
    }

    @Test
    void crea_modifica_y_borra_asignaciones() {
        ScheduleAssignment created = assign("TARDE", Assignee.employee("E1"), MONDAY, null);
        client.put("/assignments/" + created.id(), form("NOCHE", Assignee.employee("E1"), MONDAY, MONDAY.plusDays(6)), ScheduleAssignment.class);
        assertArrayEquals(new ScheduleAssignment[]{new ScheduleAssignment(created.id(), "NOCHE", Assignee.employee("E1"),
                MONDAY, MONDAY.plusDays(6))}, client.<ScheduleAssignment[]>get("/assignments", ScheduleAssignment[].class));
        client.delete("/assignments/" + created.id());
        assertThrows(NotFoundException.class, () -> client.delete("/assignments/" + created.id()));
    }

    @Test
    void rechaza_solapes_y_referencias_inexistentes() {
        assign("TARDE", Assignee.employee("E1"), MONDAY, MONDAY.plusDays(6));
        assertThrows(ConflictException.class, () -> assign("NOCHE", Assignee.employee("E1"), MONDAY.plusDays(6), null));
        assertDoesNotThrow(() -> assign("NOCHE", Assignee.employee("E1"), MONDAY.plusDays(7), null));
        assertThrows(InvalidDataException.class, () -> assign("X", Assignee.employee("E2"), MONDAY, null));
        assertThrows(InvalidDataException.class, () -> assign("TARDE", Assignee.group("X"), MONDAY, null));
        assertThrows(InvalidDataException.class, () -> client.post("/assignments", Map.of("scheduleId", "TARDE"), JsonObject.class));
        assertThrows(InvalidDataException.class, () -> client.put("/groups/A", new EmployeeGroup("A", "A", Set.of("X")), EmployeeGroup.class));
    }

    @Test
    void no_se_borra_un_horario_o_grupo_asignado_y_al_borrar_el_empleado_se_limpia_lo_suyo() {
        ScheduleAssignment ofGroup = assign("TARDE", Assignee.group("A"), MONDAY, null);
        assign("NOCHE", Assignee.employee("E1"), MONDAY, null);
        assertThrows(ConflictException.class, () -> client.delete("/schedules/TARDE"));
        assertThrows(ConflictException.class, () -> client.delete("/groups/A"));

        employees.delete("E1");
        assertArrayEquals(new ScheduleAssignment[]{ofGroup}, client.<ScheduleAssignment[]>get("/assignments", ScheduleAssignment[].class));
        assertArrayEquals(new EmployeeGroup[]{new EmployeeGroup("A", "Equipo A", Set.of("E2"))}, client.<EmployeeGroup[]>get("/groups", EmployeeGroup[].class));

        client.delete("/assignments/" + ofGroup.id());
        client.delete("/groups/A");
        client.delete("/schedules/TARDE");
    }

    private ScheduleAssignment assign(String scheduleId, Assignee assignee, LocalDate from, LocalDate to) {
        return client.post("/assignments", form(scheduleId, assignee, from, to), ScheduleAssignment.class);
    }

    private static ScheduleAssignment form(String scheduleId, Assignee assignee, LocalDate from, LocalDate to) {
        return new ScheduleAssignment(null, scheduleId, assignee, from, to);
    }

    /** Seven hours every day from {@code start}; the shift has the same code as the schedule. */
    private static Schedule schedule(String id, int start) {
        Shift shift = new Shift(id, "", List.of(new TimeSlot(LocalTime.of(start, 0), LocalTime.of((start + 7) % 24, 0))));
        return new Schedule(id, id, Schedule.Type.ROTATING, List.of(shift), List.of(id));
    }
}
