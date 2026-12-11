package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.Attendance;
import software.ulpgc.architecture.model.AttendanceRecord;
import software.ulpgc.architecture.ports.AttendanceRepository;
import software.ulpgc.common.persistence.Database;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Entries are stored in the {@code entries} table and exits in {@code exits}, each one with its {@code entry_id}. */
public class SqliteAttendanceRepository implements AttendanceRepository {
    private final Database db;

    public SqliteAttendanceRepository(Database db) {
        this.db = db;
    }

    @Override
    public void addEntry(AttendanceRecord r) {
        db.update("INSERT INTO entries(employee_id, building_id, building_name, ts) VALUES (?, ?, ?, ?)",
                r.employeeId(), r.buildingId(), r.buildingName() == null ? "" : r.buildingName(), r.ts().toString());
    }

    @Override
    public void addExit(long entryId, AttendanceRecord r) {
        db.update("INSERT INTO exits(entry_id, employee_id, building_id, building_name, ts) VALUES (?, ?, ?, ?, ?)",
                entryId, r.employeeId(), r.buildingId(), r.buildingName() == null ? "" : r.buildingName(), r.ts().toString());
    }

    @Override
    public Optional<Long> findOpenEntry(String employeeId) {
        return db.queryOne("""
                SELECT e.id FROM entries e
                WHERE e.id = (SELECT MAX(id) FROM entries WHERE employee_id = ?)
                  AND NOT EXISTS (SELECT 1 FROM exits x WHERE x.entry_id = e.id)""",
                rs -> rs.getLong("id"), employeeId);
    }

    @Override
    public List<Attendance> findByEmployee(String employeeId) {
        return db.query("""
                SELECT e.employee_id,
                       e.building_id AS in_building_id, e.building_name AS in_building_name, e.ts AS in_ts,
                       x.building_id AS out_building_id, x.building_name AS out_building_name, x.ts AS out_ts
                FROM entries e LEFT JOIN exits x ON x.entry_id = e.id
                WHERE e.employee_id = ?
                ORDER BY e.ts, e.id""",
                SqliteAttendanceRepository::map, employeeId);
    }

    @Override
    public void deleteByEmployee(String employeeId) {
        db.update("DELETE FROM exits WHERE employee_id = ?", employeeId);
        db.update("DELETE FROM entries WHERE employee_id = ?", employeeId);
    }

    private static Attendance map(ResultSet rs) throws SQLException {
        String employeeId = rs.getString("employee_id");
        AttendanceRecord entry = new AttendanceRecord(employeeId, rs.getString("in_building_id"),
                rs.getString("in_building_name"), Instant.parse(rs.getString("in_ts")), AttendanceRecord.Type.IN);
        String exitTs = rs.getString("out_ts");
        AttendanceRecord exit = exitTs == null ? null : new AttendanceRecord(employeeId, rs.getString("out_building_id"),
                rs.getString("out_building_name"), Instant.parse(exitTs), AttendanceRecord.Type.OUT);
        return new Attendance(entry, exit);
    }
}
