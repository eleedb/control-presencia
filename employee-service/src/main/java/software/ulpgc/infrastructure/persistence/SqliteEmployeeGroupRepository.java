package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.schedule.EmployeeGroup;
import software.ulpgc.architecture.ports.EmployeeGroupRepository;
import software.ulpgc.common.persistence.Database;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Groups are stored in {@code employee_groups} and their members in {@code group_members}. */
public class SqliteEmployeeGroupRepository implements EmployeeGroupRepository {
    private final Database db;

    public SqliteEmployeeGroupRepository(Database db) {
        this.db = db;
    }

    @Override
    public List<EmployeeGroup> findAll() {
        return db.query("SELECT * FROM employee_groups ORDER BY id", this::map);
    }

    @Override
    public Optional<EmployeeGroup> findById(String id) {
        return db.queryOne("SELECT * FROM employee_groups WHERE id = ?", this::map, id);
    }

    @Override
    public void save(EmployeeGroup group) {
        db.update("""
                INSERT INTO employee_groups(id, name) VALUES (?, ?)
                ON CONFLICT(id) DO UPDATE SET name = excluded.name""", group.id(), group.name());
        db.update("DELETE FROM group_members WHERE group_id = ?", group.id());
        for (String employeeId : group.employeeIds())
            db.update("INSERT INTO group_members(group_id, employee_id) VALUES (?, ?)", group.id(), employeeId);
    }

    @Override
    public void delete(String id) {
        db.update("DELETE FROM employee_groups WHERE id = ?", id);
    }

    private EmployeeGroup map(ResultSet rs) throws SQLException {
        String id = rs.getString("id");
        List<String> members = db.query("SELECT employee_id FROM group_members WHERE group_id = ?", r -> r.getString(1), id);
        return new EmployeeGroup(id, rs.getString("name"), Set.copyOf(members));
    }
}
