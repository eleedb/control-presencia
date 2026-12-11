package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.Employee;
import software.ulpgc.architecture.ports.EmployeeRepository;
import software.ulpgc.common.persistence.Database;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class SqliteEmployeeRepository implements EmployeeRepository {
    private final Database db;

    public SqliteEmployeeRepository(Database db) {
        this.db = db;
    }

    @Override
    public List<Employee> findAll() {
        return db.query("SELECT * FROM employees ORDER BY id", SqliteEmployeeRepository::map);
    }

    @Override
    public Optional<Employee> findById(String id) {
        return db.queryOne("SELECT * FROM employees WHERE id = ?", SqliteEmployeeRepository::map, id);
    }

    @Override
    public void save(Employee e) {
        db.update("""
                INSERT INTO employees(id, name, surname, job, start_time, end_time, since, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET
                    name = excluded.name, surname = excluded.surname, job = excluded.job,
                    start_time = excluded.start_time, end_time = excluded.end_time,
                    since = excluded.since, active = excluded.active""",
                e.id(), e.name(), e.surname(), e.job(), e.startTime().toString(), e.endTime().toString(),
                e.since().toString(), e.active() ? 1 : 0);
    }

    @Override
    public boolean delete(String id) {
        return db.update("DELETE FROM employees WHERE id = ?", id) > 0;
    }

    private static Employee map(ResultSet rs) throws SQLException {
        return new Employee(rs.getString("id"), rs.getString("name"), rs.getString("surname"), rs.getString("job"),
                LocalTime.parse(rs.getString("start_time")), LocalTime.parse(rs.getString("end_time")),
                LocalDate.parse(rs.getString("since")), rs.getInt("active") == 1);
    }
}
