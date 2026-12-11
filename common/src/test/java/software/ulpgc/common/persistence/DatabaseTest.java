package software.ulpgc.common.persistence;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.common.error.PersistenceException;
import software.ulpgc.common.persistence.Database.Migration;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseTest {
    @TempDir
    Path dir;

    private static final List<Migration> V1 = List.of(
            Migration.of("tabla de notas", "CREATE TABLE notes (id INTEGER PRIMARY KEY, text TEXT NOT NULL)"));
    private static final List<Migration> V2 = List.of(V1.getFirst(),
            Migration.of("prioridad", "ALTER TABLE notes ADD COLUMN priority INTEGER NOT NULL DEFAULT 0",
                    "UPDATE notes SET priority = 1"));

    @Test
    void aplica_las_migraciones_y_guarda_la_version() {
        Database db = new Database(file(), V1);
        assertEquals(1, db.schemaVersion());
        db.update("INSERT INTO notes(text) VALUES (?)", "hola");
        assertEquals(List.of("hola"), db.query("SELECT text FROM notes", rs -> rs.getString(1)));
    }

    @Test
    void al_reabrir_solo_aplica_las_migraciones_nuevas() {
        new Database(file(), V1).update("INSERT INTO notes(text) VALUES (?)", "vieja");
        Database upgraded = new Database(file(), V2);
        assertEquals(2, upgraded.schemaVersion());
        assertEquals(1, upgraded.queryOne("SELECT priority FROM notes", rs -> rs.getInt(1)).orElseThrow());
        assertEquals(2, new Database(file(), V2).schemaVersion()); // idempotent
    }

    @Test
    void una_migracion_que_falla_no_deja_cambios_a_medias() {
        List<Migration> broken = List.of(V1.getFirst(),
                Migration.of("rota", "ALTER TABLE notes ADD COLUMN extra TEXT", "ESTO NO ES SQL"));
        assertThrows(PersistenceException.class, () -> new Database(file(), broken));
        Database db = new Database(file(), V1);
        assertEquals(1, db.schemaVersion());
        assertThrows(PersistenceException.class, () -> db.query("SELECT extra FROM notes", rs -> rs.getString(1)));
    }

    private String file() {
        return dir.resolve("test.db").toString();
    }
}
