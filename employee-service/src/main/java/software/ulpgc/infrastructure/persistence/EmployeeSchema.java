package software.ulpgc.infrastructure.persistence;

import software.ulpgc.common.persistence.Database;
import software.ulpgc.common.persistence.Database.Migration;

import java.util.List;

/**
 * Schema of {@code employees.db}. A published migration is never changed:
 * every change is a new migration at the end of the list.
 */
public final class EmployeeSchema {
    private EmployeeSchema() {
    }

    public static final List<Migration> MIGRATIONS = List.of(
            Migration.of("esquema inicial de empleados y fichajes",
                    """
                    CREATE TABLE IF NOT EXISTS employees (
                        id         TEXT PRIMARY KEY,
                        name       TEXT NOT NULL,
                        surname    TEXT NOT NULL DEFAULT '',
                        job        TEXT NOT NULL DEFAULT '',
                        start_time TEXT NOT NULL,
                        end_time   TEXT NOT NULL,
                        since      TEXT NOT NULL,
                        active     INTEGER NOT NULL DEFAULT 1,
                        pin_hash   TEXT NOT NULL
                    )""",
                    """
                    CREATE TABLE IF NOT EXISTS attendance (
                        id            INTEGER PRIMARY KEY AUTOINCREMENT,
                        employee_id   TEXT NOT NULL,
                        building_id   TEXT NOT NULL,
                        building_name TEXT NOT NULL DEFAULT '',
                        ts            TEXT NOT NULL,
                        type          TEXT NOT NULL
                    )""",
                    "CREATE INDEX IF NOT EXISTS idx_attendance_employee ON attendance(employee_id)"),
            Migration.of("credenciales en una tabla aparte",
                    """
                    CREATE TABLE credentials (
                        employee_id TEXT PRIMARY KEY REFERENCES employees(id) ON DELETE CASCADE,
                        pin_hash    TEXT NOT NULL
                    )""",
                    "INSERT INTO credentials(employee_id, pin_hash) SELECT id, pin_hash FROM employees WHERE pin_hash <> ''",
                    "ALTER TABLE employees DROP COLUMN pin_hash"),
            Migration.of("tipo de fichaje en mayúsculas (IN/OUT)",
                    "UPDATE attendance SET type = UPPER(type)"),
            Migration.of("entradas y salidas en dos tablas; cada salida enlazada con su entrada",
                    """
                    CREATE TABLE entries (
                        id            INTEGER PRIMARY KEY AUTOINCREMENT,
                        employee_id   TEXT NOT NULL,
                        building_id   TEXT NOT NULL,
                        building_name TEXT NOT NULL DEFAULT '',
                        ts            TEXT NOT NULL
                    )""",
                    "CREATE INDEX idx_entries_employee ON entries(employee_id)",
                    """
                    CREATE TABLE exits (
                        id            INTEGER PRIMARY KEY AUTOINCREMENT,
                        entry_id      INTEGER NOT NULL UNIQUE REFERENCES entries(id) ON DELETE CASCADE,
                        employee_id   TEXT NOT NULL,
                        building_id   TEXT NOT NULL,
                        building_name TEXT NOT NULL DEFAULT '',
                        ts            TEXT NOT NULL
                    )""",
                    "CREATE INDEX idx_exits_employee ON exits(employee_id)",
                    """
                    INSERT INTO entries(employee_id, building_id, building_name, ts)
                    SELECT employee_id, building_id, building_name, ts FROM attendance
                    WHERE type = 'IN' ORDER BY ts, id""",
                    // each old exit is linked to the latest earlier entry of the same day; if an entry
                    // had several exits the last one is kept (as it was scored before) and exits without an entry are lost
                    """
                    INSERT OR IGNORE INTO exits(entry_id, employee_id, building_id, building_name, ts)
                    SELECT (SELECT e.id FROM entries e
                            WHERE e.employee_id = a.employee_id AND e.ts <= a.ts
                              AND substr(e.ts, 1, 10) = substr(a.ts, 1, 10)
                            ORDER BY e.ts DESC, e.id DESC LIMIT 1),
                           a.employee_id, a.building_id, a.building_name, a.ts
                    FROM attendance a WHERE a.type = 'OUT' ORDER BY a.ts DESC""",
                    "DROP TABLE attendance")
    );

    public static Database open(String file) {
        return new Database(file, MIGRATIONS);
    }
}
