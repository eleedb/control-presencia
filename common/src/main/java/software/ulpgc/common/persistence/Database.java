package software.ulpgc.common.persistence;

import software.ulpgc.common.error.PersistenceException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Access to a SQLite database that removes the repeated JDBC code from the repositories.
 * When opened, it applies the pending migrations (see {@link SchemaMigrator}).
 */
public class Database {
    /** Turns the current row of a {@link ResultSet} into an object. */
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet row) throws SQLException;
    }

    /** One step in the evolution of the schema. Each statement runs separately. */
    public record Migration(String description, List<String> statements) {
        public static Migration of(String description, String... statements) {
            return new Migration(description, List.of(statements));
        }
    }

    private final String url;

    public Database(String file, List<Migration> migrations) {
        this.url = "jdbc:sqlite:" + file;
        migrate(migrations);
    }

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
        try (Connection c = connect(); PreparedStatement ps = prepare(c, sql, args); ResultSet rs = ps.executeQuery()) {
            List<T> result = new ArrayList<>();
            while (rs.next()) result.add(mapper.map(rs));
            return result;
        } catch (SQLException e) {
            throw new PersistenceException("Error en la consulta: " + sql, e);
        }
    }

    public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... args) {
        return query(sql, mapper, args).stream().findFirst();
    }

    /** Runs an INSERT/UPDATE/DELETE and returns the number of affected rows. */
    public int update(String sql, Object... args) {
        try (Connection c = connect(); PreparedStatement ps = prepare(c, sql, args)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenceException("Error al ejecutar: " + sql, e);
        }
    }

    /** Current schema version. */
    public int schemaVersion() {
        try (Connection c = connect()) {
            return SchemaMigrator.version(c);
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo leer la versión del esquema", e);
        }
    }

    private void migrate(List<Migration> migrations) {
        try (Connection c = connect()) {
            SchemaMigrator.migrate(c, migrations);
        } catch (SQLException e) {
            throw new PersistenceException("No se pudo actualizar el esquema de " + url, e);
        }
    }

    private static PreparedStatement prepare(Connection c, String sql, Object... args) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
        return ps;
    }

    private Connection connect() throws SQLException {
        Connection connection = DriverManager.getConnection(url);
        try (Statement st = connection.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");  // so that ON DELETE CASCADE works
            st.execute("PRAGMA busy_timeout = 5000"); // wait instead of failing if another request is writing
        }
        return connection;
    }
}
