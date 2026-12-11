package software.ulpgc.infrastructure.persistence;

import software.ulpgc.architecture.ports.CredentialRepository;
import software.ulpgc.common.persistence.Database;

import java.util.Optional;

public class SqliteCredentialRepository implements CredentialRepository {
    private final Database db;

    public SqliteCredentialRepository(Database db) {
        this.db = db;
    }

    @Override
    public Optional<String> findPinHash(String employeeId) {
        return db.queryOne("SELECT pin_hash FROM credentials WHERE employee_id = ?", rs -> rs.getString(1), employeeId);
    }

    @Override
    public void savePinHash(String employeeId, String pinHash) {
        db.update("""
                INSERT INTO credentials(employee_id, pin_hash) VALUES (?, ?)
                ON CONFLICT(employee_id) DO UPDATE SET pin_hash = excluded.pin_hash""", employeeId, pinHash);
    }

    @Override
    public void deletePinHash(String employeeId) {
        db.update("DELETE FROM credentials WHERE employee_id = ?", employeeId);
    }
}
