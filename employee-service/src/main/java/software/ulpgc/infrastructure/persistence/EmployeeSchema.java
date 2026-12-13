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
                    initialEmployeesTable(),
                    initialAttendanceTable(),
                    "CREATE INDEX IF NOT EXISTS idx_attendance_employee ON attendance(employee_id)"),
            Migration.of("credenciales en una tabla aparte",
                    createCredentialsTable(),
                    "INSERT INTO credentials(employee_id, pin_hash) SELECT id, pin_hash FROM employees WHERE pin_hash <> ''",
                    "ALTER TABLE employees DROP COLUMN pin_hash"),
            Migration.of("tipo de fichaje en mayúsculas (IN/OUT)",
                    "UPDATE attendance SET type = UPPER(type)"),
            Migration.of("entradas y salidas en dos tablas; cada salida enlazada con su entrada",
                    createEntriesTable(),
                    "CREATE INDEX idx_entries_employee ON entries(employee_id)",
                    createExitsTable(),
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
                    "DROP TABLE attendance"),
            Migration.of("horarios, grupos, asignaciones, incidencias y registro de cambios",
                    createSchedulesTable(),
                    "CREATE TABLE employee_groups (id TEXT PRIMARY KEY, name TEXT NOT NULL)",
                    createGroupMembersTable(),
                    createScheduleAssignmentsTable(),
                    createIncidentsTable(),
                    "CREATE INDEX idx_incidents_employee ON incidents(employee_id)",
                    createChangesTable())
    );

    private static String createIncidentsTable() {
        return """
                CREATE TABLE incidents (
                    id          TEXT PRIMARY KEY,
                    employee_id TEXT NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                    type        TEXT NOT NULL,
                    justified   INTEGER NOT NULL,
                    start_ts    TEXT NOT NULL,
                    end_ts      TEXT NOT NULL,
                    notes       TEXT NOT NULL DEFAULT ''
                )""";
    }

    private static String createChangesTable() {
        return """
                CREATE TABLE changes (
                    id        INTEGER PRIMARY KEY AUTOINCREMENT,
                    ts        TEXT NOT NULL,
                    entity    TEXT NOT NULL,
                    entity_id TEXT NOT NULL,
                    action    TEXT NOT NULL,
                    details   TEXT NOT NULL
                )""";
    }

    private static String createGroupMembersTable() {
        return """
                CREATE TABLE group_members (
                    group_id    TEXT NOT NULL REFERENCES employee_groups(id) ON DELETE CASCADE,
                    employee_id TEXT NOT NULL REFERENCES employees(id) ON DELETE CASCADE,
                    PRIMARY KEY (group_id, employee_id)
                )""";
    }

    private static String createScheduleAssignmentsTable() {
        return """
                CREATE TABLE schedule_assignments (
                    id          TEXT PRIMARY KEY,
                    schedule_id TEXT NOT NULL REFERENCES schedules(id),
                    employee_id TEXT REFERENCES employees(id) ON DELETE CASCADE,
                    group_id    TEXT REFERENCES employee_groups(id),
                    start_date  TEXT NOT NULL,
                    end_date    TEXT,
                    CHECK ((employee_id IS NULL) <> (group_id IS NULL))
                )""";
    }

    private static String createSchedulesTable() {
        return """
                CREATE TABLE schedules (
                    id     TEXT PRIMARY KEY,
                    name   TEXT NOT NULL,
                    type   TEXT NOT NULL,
                    shifts TEXT NOT NULL,
                    days   TEXT NOT NULL
                )""";
    }

    private static String createExitsTable() {
        return """
                CREATE TABLE exits (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    entry_id      INTEGER NOT NULL UNIQUE REFERENCES entries(id) ON DELETE CASCADE,
                    employee_id   TEXT NOT NULL,
                    building_id   TEXT NOT NULL,
                    building_name TEXT NOT NULL DEFAULT '',
                    ts            TEXT NOT NULL
                )""";
    }

    private static String createEntriesTable() {
        return """
                CREATE TABLE entries (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id   TEXT NOT NULL,
                    building_id   TEXT NOT NULL,
                    building_name TEXT NOT NULL DEFAULT '',
                    ts            TEXT NOT NULL
                )""";
    }

    private static String createCredentialsTable() {
        return """
                CREATE TABLE credentials (
                    employee_id TEXT PRIMARY KEY REFERENCES employees(id) ON DELETE CASCADE,
                    pin_hash    TEXT NOT NULL
                )""";
    }

    private static String initialAttendanceTable() {
        return """
                CREATE TABLE IF NOT EXISTS attendance (
                    id            INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id   TEXT NOT NULL,
                    building_id   TEXT NOT NULL,
                    building_name TEXT NOT NULL DEFAULT '',
                    ts            TEXT NOT NULL,
                    type          TEXT NOT NULL
                )""";
    }

    private static String initialEmployeesTable() {
        return """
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
                )""";
    }

    public static Database open(String file) {
        return new Database(file, MIGRATIONS);
    }
}
