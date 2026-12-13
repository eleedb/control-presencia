package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.schedule.Incident;
import software.ulpgc.architecture.ports.IncidentRepository;
import software.ulpgc.common.persistence.Database;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class SqliteIncidentRepository implements IncidentRepository {
    private final Database db;

    public SqliteIncidentRepository(Database db) {
        this.db = db;
    }

    @Override
    public List<Incident> findAll() {
        return db.query("SELECT * FROM incidents ORDER BY start_ts DESC, id", SqliteIncidentRepository::map);
    }

    @Override
    public List<Incident> findByEmployee(String employeeId) {
        return db.query("SELECT * FROM incidents WHERE employee_id = ? ORDER BY start_ts, id", SqliteIncidentRepository::map, employeeId);
    }

    @Override
    public Optional<Incident> findById(String id) {
        return db.queryOne("SELECT * FROM incidents WHERE id = ?", SqliteIncidentRepository::map, id);
    }

    @Override
    public void save(Incident i) {
        db.update("""
                INSERT INTO incidents(id, employee_id, type, justified, start_ts, end_ts, notes) VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    employee_id = excluded.employee_id, type = excluded.type, justified = excluded.justified,
                    start_ts = excluded.start_ts, end_ts = excluded.end_ts, notes = excluded.notes""",
                i.id(), i.employeeId(), i.type().name(), i.justified() ? 1 : 0, i.start().toString(), i.end().toString(), i.notes());
    }

    @Override
    public void delete(String id) {
        db.update("DELETE FROM incidents WHERE id = ?", id);
    }

    private static Incident map(ResultSet rs) throws SQLException {
        return new Incident(rs.getString("id"), rs.getString("employee_id"), Incident.Type.valueOf(rs.getString("type")),
                rs.getInt("justified") == 1, LocalDateTime.parse(rs.getString("start_ts")),
                LocalDateTime.parse(rs.getString("end_ts")), rs.getString("notes"));
    }
}
