package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.Change;
import software.ulpgc.architecture.ports.ChangeRepository;
import software.ulpgc.common.persistence.Database;

import java.time.Instant;
import java.util.List;

/** The changes have no foreign keys: they must survive the deletion of what they talk about. */
public class SqliteChangeRepository implements ChangeRepository {
    private final Database db;

    public SqliteChangeRepository(Database db) {
        this.db = db;
    }

    @Override
    public void add(Change c) {
        db.update("INSERT INTO changes(ts, entity, entity_id, action, details) VALUES (?, ?, ?, ?, ?)",
                c.ts().toString(), c.entity().name(), c.entityId(), c.action().name(), c.details());
    }

    @Override
    public List<Change> findLatest(int limit) {
        return db.query("SELECT * FROM changes ORDER BY id DESC LIMIT ?", rs -> new Change(Instant.parse(rs.getString("ts")),
                Change.Entity.valueOf(rs.getString("entity")), rs.getString("entity_id"),
                Change.Action.valueOf(rs.getString("action")), rs.getString("details")), limit);
    }
}
