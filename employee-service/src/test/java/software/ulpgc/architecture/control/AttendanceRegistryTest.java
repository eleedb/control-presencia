package software.ulpgc.architecture.control;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.control.AttendanceHistory;
import software.ulpgc.architecture.domain.control.AttendanceRegistry;
import software.ulpgc.architecture.domain.control.ScoreBoard;
import software.ulpgc.architecture.domain.control.scoring.ScoreCalculator;
import software.ulpgc.architecture.domain.control.scoring.ScoringPolicy;
import software.ulpgc.architecture.domain.control.scoring.WeekdayCalendar;
import software.ulpgc.architecture.domain.control.AttendanceRegistry.Result;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.ScoreReport;
import software.ulpgc.common.error.NotFoundException;

import java.time.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceRegistryTest {
    private static final ZoneId ZONE = ZoneOffset.UTC;
    private static final LocalDate MONDAY = LocalDate.of(2026, 11, 2);

    private final InMemoryStore store = new InMemoryStore();
    private final Clock clock = Clock.fixed(MONDAY.atTime(20, 0).toInstant(ZoneOffset.UTC), ZONE);
    private final AttendanceRegistry registry = new AttendanceRegistry(store, store);
    private final AttendanceHistory history = new AttendanceHistory(store, store);
    private final ScoreBoard scoreBoard = new ScoreBoard(store, store,
            ScoreCalculator.standard(ScoringPolicy.standard(), new WeekdayCalendar(), ZONE), clock);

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
    void la_salida_cierra_la_ultima_entrada() {
        store.save(employee("E1", true));
        AttendanceRecord forgotten = record("E1", "08:00", AttendanceRecord.Type.IN);
        AttendanceRecord in = record("E1", "10:00", AttendanceRecord.Type.IN);
        AttendanceRecord out = record("E1", "14:00", AttendanceRecord.Type.OUT);
        registry.register(forgotten);
        registry.register(in);
        registry.register(out);
        assertEquals(List.of(new Attendance(forgotten, null), new Attendance(in, out)), store.findByEmployee("E1"));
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
