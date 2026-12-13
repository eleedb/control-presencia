package software.ulpgc.architecture.control;

import org.junit.jupiter.api.Test;
import software.ulpgc.architecture.domain.control.EmployeeAuthenticator;
import software.ulpgc.architecture.domain.control.EmployeeDirectory;
import software.ulpgc.architecture.domain.control.ChangeLog;
import software.ulpgc.architecture.domain.control.PinCredentials;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.model.EmployeeDetails;
import software.ulpgc.architecture.ports.PinHasher;
import software.ulpgc.common.error.ConflictException;
import software.ulpgc.common.error.InvalidDataException;
import software.ulpgc.common.error.NotFoundException;

import java.time.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeDirectoryTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    /** Trivial hasher: the test checks the use case, not the algorithm. */
    private final PinHasher hasher = new PinHasher() {
        public String hash(String id, String pin) {
            return id + "#" + pin;
        }

        public boolean matches(String id, String pin, String stored) {
            return hash(id, pin).equals(stored);
        }
    };
    private final InMemoryStore store = new InMemoryStore();
    private final InMemoryChanges changes = new InMemoryChanges();
    private final Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
    private final PinCredentials pins = new PinCredentials(store, hasher);
    private final EmployeeDirectory directory = new EmployeeDirectory(store, pins, store, new ChangeLog(changes, clock), clock);
    private final EmployeeAuthenticator authenticator = new EmployeeAuthenticator(store, pins);

    @Test
    void al_crear_se_fija_la_fecha_de_alta_y_se_guarda_el_pin_transformado() {
        Employee created = directory.create(details("E1", true), "1234");
        assertEquals(TODAY, created.since());
        assertEquals("E1#1234", store.findPinHash("E1").orElseThrow());
        assertEquals(Employee.DEFAULT_START, created.startTime());
    }

    @Test
    void no_se_puede_repetir_el_id_ni_usar_un_pin_no_valido() {
        directory.create(details("E1", true), "1234");
        assertThrows(ConflictException.class, () -> directory.create(details("E1", true), "1234"));
        assertThrows(InvalidDataException.class, () -> directory.create(details("E2", true), "12"));
        assertThrows(InvalidDataException.class, () -> directory.create(details("E3", true), "abcd"));
        assertTrue(store.findById("E2").isEmpty());
    }

    @Test
    void autentica_solo_con_pin_correcto_y_empleado_activo() {
        directory.create(details("E1", true), "1234");
        directory.create(details("E2", false), "1234");
        assertTrue(authenticator.authenticate("E1", "1234").isPresent());
        assertTrue(authenticator.authenticate("E1", "0000").isEmpty());
        assertTrue(authenticator.authenticate("E2", "1234").isEmpty());
        assertTrue(authenticator.authenticate("E9", "1234").isEmpty());
        assertTrue(authenticator.authenticate("E1", null).isEmpty());
    }

    @Test
    void actualizar_conserva_la_fecha_de_alta_y_el_pin_si_no_se_cambia() {
        directory.create(details("E1", true), "1234");
        EmployeeDetails changed = new EmployeeDetails("E1", "Ana María", "", "Jefa",
                LocalTime.of(7, 0), LocalTime.of(13, 0), true);
        Employee updated = directory.update("E1", changed, "");
        assertEquals(TODAY, updated.since());
        assertEquals("Ana María", updated.name());
        assertTrue(authenticator.authenticate("E1", "1234").isPresent());

        directory.update("E1", changed, "5678");
        assertTrue(authenticator.authenticate("E1", "5678").isPresent());
    }

    @Test
    void borrar_elimina_credenciales_e_historial() {
        directory.create(details("E1", true), "1234");
        store.addEntry(new AttendanceRecord("E1", "B1", "Informática", Instant.now(), AttendanceRecord.Type.IN));
        directory.delete("E1");
        assertFalse(store.hasPin("E1"));
        assertTrue(store.findByEmployee("E1").isEmpty());
        assertThrows(NotFoundException.class, () -> directory.delete("E1"));
        assertThrows(NotFoundException.class, () -> directory.get("E1"));
    }

    @Test
    void las_modificaciones_quedan_registradas_sin_el_pin() {
        directory.create(details("E1", true), "1234");
        EmployeeDetails boss = new EmployeeDetails("E1", "Ana", "Pérez", "Jefa", null, null, true);
        directory.update("E1", boss, "5678");
        directory.update("E1", boss, "");   // nothing changes: nothing is recorded
        directory.delete("E1");

        assertEquals(List.of("DELETED", "UPDATED", "UPDATED", "CREATED"),
                changes.findLatest(10).stream().map(c -> c.action().name()).toList());
        assertEquals("PIN anterior → PIN nuevo", changes.findLatest(10).get(1).details());
        assertEquals("Ana Pérez, Dev, 08:00-14:00, activo → Ana Pérez, Jefa, 08:00-14:00, activo", changes.findLatest(10).get(2).details());
        assertTrue(changes.findLatest(10).stream().noneMatch(c -> c.details().contains("1234") || c.details().contains("5678")));
    }

    @Test
    void los_datos_del_empleado_se_validan() {
        assertThrows(InvalidDataException.class, () -> directory.create(
                new EmployeeDetails("E1", " ", "", "", null, null, true), "1234"));
        assertThrows(InvalidDataException.class, () -> directory.create(
                new EmployeeDetails("E1", "Ana", "", "", LocalTime.of(14, 0), LocalTime.of(8, 0), true), "1234"));
    }

    private static EmployeeDetails details(String id, boolean active) {
        return new EmployeeDetails(id, "Ana", "Pérez", "Dev", null, null, active);
    }
}
