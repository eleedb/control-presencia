package software.ulpgc.infrastructure.messaging;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.control.AttendanceRegistry;
import software.ulpgc.architecture.domain.control.AttendanceRegistry.Result;
import software.ulpgc.architecture.control.InMemoryStore;
import software.ulpgc.architecture.control.BaseWorkPlanner;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.common.contract.AttendanceMessage;
import software.ulpgc.common.contract.AttendanceType;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.json.Json;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class AttendanceMessageHandlerTest {
    private final InMemoryStore store = new InMemoryStore();
    private final AttendanceMessageHandler handler = new AttendanceMessageHandler(new AttendanceRegistry(store, store,
            new BaseWorkPlanner(),
            Clock.fixed(Instant.parse("2026-11-03T00:00:00Z"), ZoneOffset.UTC)));

    @Test
    void un_mensaje_del_contrato_se_guarda_como_fichaje() {
        store.save(new Employee("E001", "Elena", "", "", null, null, LocalDate.of(2026, 11, 1), true));

        assertEquals(Result.REGISTERED, handler.handle(message("2026-11-02T08:00:00Z", AttendanceType.IN)));
        assertEquals(Result.REGISTERED, handler.handle(message("2026-11-02T14:00:00Z", AttendanceType.OUT)));
        AttendanceRecord exit = store.findByEmployee("E001").getFirst().exit();
        assertEquals(AttendanceRecord.Type.OUT, exit.type());
        assertEquals("Informática", exit.buildingName());
    }

    @Test
    void una_salida_sin_entrada_no_se_guarda() {
        store.save(new Employee("E001", "Elena", "", "", null, null, LocalDate.of(2026, 11, 1), true));
        assertEquals(Result.NO_OPEN_ENTRY, handler.handle(message("2026-11-02T14:00:00Z", AttendanceType.OUT)));
        assertTrue(store.findByEmployee("E001").isEmpty());
    }

    @Test
    void un_empleado_desconocido_se_descarta() {
        String json = """
                {"ts":"2026-11-02T08:00:00Z","building":{"id":"B1","name":"X"},"employee":{"id":"E9"},"type":"IN"}""";
        assertEquals(Result.UNKNOWN_EMPLOYEE, handler.handle(json));
    }

    @Test
    void un_mensaje_incompleto_es_invalido() {
        assertThrows(InvalidDataException.class, () -> handler.handle("{\"type\":\"IN\"}"));
    }

    private static String message(String ts, AttendanceType type) {
        return Json.write(new AttendanceMessage(Instant.parse(ts), new AttendanceMessage.BuildingRef("B1", "Informática"),
                new AttendanceMessage.EmployeeRef("E001", "Elena", "García"), type));
    }
}
