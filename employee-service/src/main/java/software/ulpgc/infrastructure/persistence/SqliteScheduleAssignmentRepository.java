package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.schedule.Assignee;
import software.ulpgc.architecture.model.schedule.ScheduleAssignment;
import software.ulpgc.architecture.ports.ScheduleAssignmentRepository;
import software.ulpgc.common.persistence.Database;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Each assignment fills either {@code employee_id} or {@code group_id}, so that both can be real foreign keys. */
public class SqliteScheduleAssignmentRepository implements ScheduleAssignmentRepository {
    private final Database db;

    public SqliteScheduleAssignmentRepository(Database db) {
        this.db = db;
    }

    @Override
    public List<ScheduleAssignment> findAll() {
        return db.query("SELECT * FROM schedule_assignments ORDER BY start_date, id", SqliteScheduleAssignmentRepository::map);
    }

    @Override
    public Optional<ScheduleAssignment> findById(String id) {
        return db.queryOne("SELECT * FROM schedule_assignments WHERE id = ?", SqliteScheduleAssignmentRepository::map, id);
    }

    @Override
    public void save(ScheduleAssignment a) {
        boolean employee = a.assignee().type() == Assignee.Type.EMPLOYEE;
        db.update("""
                INSERT INTO schedule_assignments(id, schedule_id, employee_id, group_id, start_date, end_date)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    schedule_id = excluded.schedule_id, employee_id = excluded.employee_id, group_id = excluded.group_id,
                    start_date = excluded.start_date, end_date = excluded.end_date""",
                a.id(), a.scheduleId(), employee ? a.assignee().id() : null, employee ? null : a.assignee().id(),
                a.from().toString(), a.to() == null ? null : a.to().toString());
    }

    @Override
    public void delete(String id) {
        db.update("DELETE FROM schedule_assignments WHERE id = ?", id);
    }

    private static ScheduleAssignment map(ResultSet rs) throws SQLException {
        String employeeId = rs.getString("employee_id");
        Assignee assignee = employeeId != null ? Assignee.employee(employeeId) : Assignee.group(rs.getString("group_id"));
        String end = rs.getString("end_date");
        return new ScheduleAssignment(rs.getString("id"), rs.getString("schedule_id"), assignee,
                LocalDate.parse(rs.getString("start_date")), end == null ? null : LocalDate.parse(end));
    }
}
