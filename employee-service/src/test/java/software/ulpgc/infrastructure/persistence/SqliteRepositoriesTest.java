package software.ulpgc.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.model.Employee;
import software.ulpgc.common.persistence.Database;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SqliteRepositoriesTest {
    @TempDir
    Path dir;

    private final Employee ana = new Employee("E1", "Ana", "Pérez", "Dev",
            LocalTime.of(8, 0), LocalTime.of(14, 0), LocalDate.of(2026, 11, 2), true);

    @Test
    void guarda_y_lee_empleados_credenciales_y_fichajes() {
        Database db = EmployeeSchema.open(file());
        var employees = new SqliteEmployeeRepository(db);
        var credentials = new SqliteCredentialRepository(db);
        var attendance = new SqliteAttendanceRepository(db);

        employees.save(ana);
        credentials.savePinHash("E1", "hash1");
        credentials.savePinHash("E1", "hash2");
        attendance.addEntry(new AttendanceRecord("E1", "B1", "Informática", Instant.parse("2026-11-02T08:00:00Z"), AttendanceRecord.Type.IN));

        assertEquals(ana, employees.findById("E1").orElseThrow());
        assertEquals("hash2", credentials.findPinHash("E1").orElseThrow());
        assertEquals(AttendanceRecord.Type.IN, attendance.findByEmployee("E1").getFirst().entry().type());

        employees.save(ana.with(new software.ulpgc.architecture.model.EmployeeDetails("E1", "Ana", "", "Jefa",
                LocalTime.of(7, 0), LocalTime.of(13, 0), false)));
        assertEquals("Jefa", employees.findById("E1").orElseThrow().job());
        assertEquals(1, employees.findAll().size());
    }

    @Test
    void las_entradas_y_salidas_se_guardan_aparte_y_se_reconstruyen_juntas() {
        var attendance = new SqliteAttendanceRepository(EmployeeSchema.open(file()));
        AttendanceRecord in = new AttendanceRecord("E1", "B1", "Informática", Instant.parse("2026-11-02T08:00:00Z"), AttendanceRecord.Type.IN);
        AttendanceRecord out = new AttendanceRecord("E1", "B2", "Biblioteca", Instant.parse("2026-11-02T14:00:00Z"), AttendanceRecord.Type.OUT);

        assertTrue(attendance.findOpenEntry("E1").isEmpty());
        attendance.addEntry(in);
        long entryId = attendance.findOpenEntry("E1").orElseThrow();
        attendance.addExit(entryId, out);

        assertTrue(attendance.findOpenEntry("E1").isEmpty());
        assertEquals(List.of(new Attendance(in, out)), attendance.findByEmployee("E1"));
        attendance.deleteByEmployee("E1");
        assertTrue(attendance.findByEmployee("E1").isEmpty());
    }

    @Test
    void al_borrar_el_empleado_se_borran_sus_credenciales() {
        Database db = EmployeeSchema.open(file());
        var employees = new SqliteEmployeeRepository(db);
        var credentials = new SqliteCredentialRepository(db);
        employees.save(ana);
        credentials.savePinHash("E1", "hash");
        assertTrue(employees.delete("E1"));
        assertFalse(employees.delete("E1"));
        assertTrue(credentials.findPinHash("E1").isEmpty());
    }

    @Test
    void una_base_de_datos_antigua_se_migra_sin_perder_datos() throws Exception {
        // schema and data as left by the previous version of the program (without user_version)
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file()); Statement st = c.createStatement()) {
            for (String sql : EmployeeSchema.MIGRATIONS.getFirst().statements()) st.execute(sql);
            st.execute("INSERT INTO employees VALUES ('E001','Elena','García','Dev','09:00','17:00','2026-11-01',1,'abc')");
            st.execute("INSERT INTO attendance(employee_id, building_id, building_name, ts, type) VALUES "
                    + "('E001','B1','Informática','2026-11-02T08:00:00Z','In'),"
                    + "('E001','B1','Informática','2026-11-02T13:00:00Z','Out'),"
                    + "('E001','B1','Informática','2026-11-02T14:00:00Z','Out'),"   // the last exit is kept
                    + "('E001','B1','Informática','2026-11-03T08:00:00Z','In'),"    // entry without exit
                    + "('E001','B1','Informática','2026-11-04T14:00:00Z','Out')");  // exit without entry: it is lost
        }

        Database db = EmployeeSchema.open(file());
        assertEquals(EmployeeSchema.MIGRATIONS.size(), db.schemaVersion());
        assertEquals("abc", new SqliteCredentialRepository(db).findPinHash("E001").orElseThrow());
        assertEquals("Elena", new SqliteEmployeeRepository(db).findById("E001").orElseThrow().name());
        List<Attendance> attendances = new SqliteAttendanceRepository(db).findByEmployee("E001");
        assertEquals(2, attendances.size());
        assertEquals(Instant.parse("2026-11-02T08:00:00Z"), attendances.get(0).entry().ts());
        assertEquals(Instant.parse("2026-11-02T14:00:00Z"), attendances.get(0).exit().ts());
        assertEquals(Instant.parse("2026-11-03T08:00:00Z"), attendances.get(1).entry().ts());
        assertFalse(attendances.get(1).hasExit());
    }

    private String file() {
        return dir.resolve("employees.db").toString();
    }
}
