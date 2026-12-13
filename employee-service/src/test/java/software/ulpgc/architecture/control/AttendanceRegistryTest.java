package software.ulpgc.architecture.control;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.control.AttendanceHistory;
import software.ulpgc.architecture.domain.control.AttendanceRegistry;
import software.ulpgc.architecture.domain.control.ScoreBoard;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.AttendanceRegistry.Result;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.common.error.NotFoundException;
import software.ulpgc.architecture.model.schedule.Assignee;
import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.architecture.model.schedule.TimeSlot;

import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceRegistryTest {
    private static final ZoneId ZONE = ZoneOffset.UTC;
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);

    private final InMemoryStore store = new InMemoryStore();
    private final Clock clock = Clock.fixed(MONDAY.atTime(20, 0).toInstant(ZoneOffset.UTC), ZONE);
    private final AttendanceRegistry registry = new AttendanceRegistry(store, store,
            new BaseWorkPlanner(), clock);
    private final AttendanceHistory history = new AttendanceHistory(store, store);
    private final ScoreBoard scoreBoard = new ScoreBoard(store, store, new BaseWorkPlanner(),
            ScoreCalculator.standard(ScoringPolicy.standard(), ZONE), clock);

    @Test
    void los_fichajes_de_empleados_desconocidos_se_descartan() {
        assertEquals(Result.UNKNOWN_EMPLOYEE, registry.register(record("E9", "08:00", AttendanceRecord.Type.IN)));
        assertEquals(Result.UNKNOWN_EMPLOYEE, registry.register(record("E9", "14:00", AttendanceRecord.Type.OUT)));
        assertTrue(store.findByEmployee("E9").isEmpty());
    }

    @Test
    void la_asistencia_se_reconstruye_con_la_entrada_y_su_salida() {
        store.save(employee("E1", true));
        AttendanceRecord in = record("E1", "08:00", AttendanceRecord.Type.IN);
        AttendanceRecord out = record("E1", "14:00", AttendanceRecord.Type.OUT);
        assertEquals(Result.REGISTERED, registry.register(in));
        assertEquals(Result.REGISTERED, registry.register(out));
        assertEquals(List.of(new Attendance(in, out)), store.findByEmployee("E1"));
    }

    @Test
    void una_salida_sin_entrada_abierta_se_rechaza() {
        store.save(employee("E1", true));
        assertEquals(Result.NO_OPEN_ENTRY, registry.register(record("E1", "07:00", AttendanceRecord.Type.OUT)));
        registry.register(record("E1", "08:00", AttendanceRecord.Type.IN));
        registry.register(record("E1", "14:00", AttendanceRecord.Type.OUT));
        assertEquals(Result.NO_OPEN_ENTRY, registry.register(record("E1", "15:00", AttendanceRecord.Type.OUT)));
        assertEquals(1, store.findByEmployee("E1").size());
    }

    @Test
    void una_salida_olvidada_otro_dia_no_impide_entrar_y_la_salida_cierra_la_ultima_entrada() {
        LocalDate friday = MONDAY.minusDays(3);
        store.save(new Employee("E1", "Ana", "", "", null, null, friday, true));
        AttendanceRecord forgotten = new AttendanceRecord("E1", "B1", "Informática",
                friday.atTime(8, 0).toInstant(ZoneOffset.UTC), AttendanceRecord.Type.IN);
        AttendanceRecord in = record("E1", "10:00", AttendanceRecord.Type.IN);
        AttendanceRecord out = record("E1", "14:00", AttendanceRecord.Type.OUT);
        registry.register(forgotten);
        assertEquals(Result.REGISTERED, registry.register(in));
        registry.register(out);
        assertEquals(List.of(new Attendance(forgotten, null), new Attendance(in, out)), store.findByEmployee("E1"));
    }

    @Test
    void una_entrada_con_otra_abierta_se_rechaza_con_el_motivo() {
        store.save(employee("E1", true));
        registry.register(record("E1", "08:00", AttendanceRecord.Type.IN));
        assertEquals(Result.DUPLICATE_ENTRY, registry.register(record("E1", "08:01", AttendanceRecord.Type.IN)));
        assertEquals("Ya tienes una entrada abierta desde las 08:00 del 02/11/2026. Ficha la salida antes de volver a entrar.",
                registry.check(record("E1", "08:01", AttendanceRecord.Type.IN)).message());
        assertEquals(1, store.findByEmployee("E1").size());
        registry.register(record("E1", "10:00", AttendanceRecord.Type.OUT));
        assertEquals(Result.REGISTERED, registry.register(record("E1", "10:30", AttendanceRecord.Type.IN)));
    }

    @Test
    void en_el_turno_de_noche_la_entrada_sigue_abierta_tras_la_medianoche() {
        Shift night = new Shift("N", "", List.of(new TimeSlot(LocalTime.of(22, 0), LocalTime.of(6, 0))));
        Schedule schedule = new Schedule("H", "Noches", Schedule.Type.ROTATING, List.of(night), List.of("N"));
        ScheduleAssignment assignment = new ScheduleAssignment("1", "H", Assignee.employee("E1"), MONDAY, null);
        Clock tuesday = Clock.fixed(MONDAY.plusDays(1).atTime(20, 0).toInstant(ZoneOffset.UTC), ZONE);
        AttendanceRegistry nights = new AttendanceRegistry(store, store,
                new BaseWorkPlanner(List.of(assignment), List.of(schedule)), tuesday);
        store.save(employee("E1", true));
        nights.register(record("E1", "22:00", AttendanceRecord.Type.IN));
        AttendanceRecord again = new AttendanceRecord("E1", "B1", "", MONDAY.plusDays(1).atTime(3, 0).toInstant(ZoneOffset.UTC), AttendanceRecord.Type.IN);
        assertEquals(Result.DUPLICATE_ENTRY, nights.register(again));
    }

    @Test
    void un_fichaje_anterior_al_alta_o_futuro_esta_fuera_de_periodo() {
        store.save(employee("E1", true));
        AttendanceRecord before = new AttendanceRecord("E1", "B1", "", MONDAY.minusDays(1).atTime(8, 0).toInstant(ZoneOffset.UTC), AttendanceRecord.Type.IN);
        assertEquals(Result.OUT_OF_PERIOD, registry.register(before));
        assertEquals(Result.OUT_OF_PERIOD, registry.register(record("E1", "20:10", AttendanceRecord.Type.IN)));
        assertTrue(store.findByEmployee("E1").isEmpty());
    }

    @Test
    void el_historial_va_del_mas_reciente_al_mas_antiguo() {
        store.save(employee("E1", true));
        registry.register(record("E1", "08:00", AttendanceRecord.Type.IN));
        registry.register(record("E1", "14:00", AttendanceRecord.Type.OUT));
        List<AttendanceRecord> records = history.of("E1");
        assertEquals(AttendanceRecord.Type.OUT, records.getFirst().type());
        assertThrows(NotFoundException.class, () -> history.of("E9"));
    }

    @Test
    void el_ranking_ordena_por_puntos_y_excluye_inactivos() {
        store.save(employee("E1", true));
        store.save(employee("E2", true));
        store.save(employee("E3", false));
        registry.register(record("E2", "08:00", AttendanceRecord.Type.IN));
        registry.register(record("E2", "14:00", AttendanceRecord.Type.OUT));
        List<ScoreReport.Summary> ranking = scoreBoard.ranking();
        assertEquals(List.of("E2", "E1"), ranking.stream().map(ScoreReport.Summary::employeeId).toList());
        assertEquals(15, ranking.getFirst().points());
    }

    private static Employee employee(String id, boolean active) {
        return new Employee(id, "Nombre " + id, "", "", null, null, MONDAY, active);
    }

    private static AttendanceRecord record(String employeeId, String time, AttendanceRecord.Type type) {
        return new AttendanceRecord(employeeId, "B1", "Informática",
                MONDAY.atTime(LocalTime.parse(time)).toInstant(ZoneOffset.UTC), type);
    }
}
