package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.model.Building;
import software.ulpgc.architecture.ports.BuildingRepository;
import software.ulpgc.common.persistence.Database;
import software.ulpgc.common.persistence.Database.Migration;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class SqliteBuildingRepository implements BuildingRepository {
    /** Schema of {@code buildings.db}. Every change is a new migration at the end of the list. */
    public static final List<Migration> MIGRATIONS = List.of(
            Migration.of("esquema inicial de edificios", """
                    CREATE TABLE IF NOT EXISTS buildings (
                        id      TEXT PRIMARY KEY,
                        name    TEXT NOT NULL,
                        address TEXT NOT NULL DEFAULT '',
                        active  INTEGER NOT NULL DEFAULT 1
                    )""")
    );

    private final Database db;

    public SqliteBuildingRepository(Database db) {
        this.db = db;
    }

    public static SqliteBuildingRepository open(String file) {
        return new SqliteBuildingRepository(new Database(file, MIGRATIONS));
    }

    @Override
    public List<Building> findAll() {
        return db.query("SELECT * FROM buildings ORDER BY id", SqliteBuildingRepository::map);
    }

    @Override
    public Optional<Building> findById(String id) {
        return db.queryOne("SELECT * FROM buildings WHERE id = ?", SqliteBuildingRepository::map, id);
    }

    @Override
    public void save(Building b) {
        db.update("""
                INSERT INTO buildings(id, name, address, active) VALUES (?, ?, ?, ?)
                ON CONFLICT(id) DO UPDATE SET name = excluded.name, address = excluded.address, active = excluded.active""",
                b.id(), b.name(), b.address(), b.active() ? 1 : 0);
    }

    @Override
    public boolean delete(String id) {
        return db.update("DELETE FROM buildings WHERE id = ?", id) > 0;
    }

    private static Building map(ResultSet rs) throws SQLException {
        return new Building(rs.getString("id"), rs.getString("name"), rs.getString("address"), rs.getInt("active") == 1);
    }
}
