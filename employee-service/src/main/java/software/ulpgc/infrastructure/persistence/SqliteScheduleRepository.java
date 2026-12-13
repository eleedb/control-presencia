package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.schedule.Schedule;
import software.ulpgc.architecture.model.schedule.Shift;
import software.ulpgc.architecture.ports.ScheduleRepository;
import software.ulpgc.common.json.Json;
import software.ulpgc.common.persistence.Database;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * A schedule is always read and written whole, so it takes one row of {@code schedules}, with its shifts
 * and the days of the cycle as JSON. This way saving it is a single statement and it cannot be left half written.
 */
public class SqliteScheduleRepository implements ScheduleRepository {
    private final Database db;

    public SqliteScheduleRepository(Database db) {
        this.db = db;
    }

    @Override
    public List<Schedule> findAll() {
        return db.query("SELECT * FROM schedules ORDER BY id", SqliteScheduleRepository::map);
    }

    @Override
    public Optional<Schedule> findById(String id) {
        return db.queryOne("SELECT * FROM schedules WHERE id = ?", SqliteScheduleRepository::map, id);
    }

    @Override
    public void save(Schedule s) {
        db.update("""
                INSERT INTO schedules(id, name, type, shifts, days) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    name = excluded.name, type = excluded.type, shifts = excluded.shifts, days = excluded.days""",
                s.id(), s.name(), s.type().name(), Json.write(s.shifts()), Json.write(s.days()));
    }

    @Override
    public void delete(String id) {
        db.update("DELETE FROM schedules WHERE id = ?", id);
    }

    private static Schedule map(ResultSet rs) throws SQLException {
        Shift[] shifts = Json.read(rs.getString("shifts"), Shift[].class);
        String[] days = Json.read(rs.getString("days"), String[].class);
        return new Schedule(rs.getString("id"), rs.getString("name"), Schedule.Type.valueOf(rs.getString("type")),
                List.of(shifts), List.of(days));
    }
}
