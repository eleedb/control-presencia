package software.ulpgc.common.persistence;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.ulpgc.common.persistence.Database.Migration;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

/**
 * Keeps the schema up to date. The version is stored in {@code PRAGMA user_version}: the migrations not
 * applied yet are run in order, each in its own transaction. This way a database created by
 * an old version of the program upgrades itself.
 */
final class SchemaMigrator {
    private static final Logger log = LoggerFactory.getLogger(SchemaMigrator.class);

    private SchemaMigrator() {
    }

    static void migrate(Connection c, List<Migration> migrations) throws SQLException {
        for (int v = version(c); v < migrations.size(); v++) apply(c, v + 1, migrations.get(v));
    }

    static int version(Connection c) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("PRAGMA user_version")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static void apply(Connection c, int version, Migration migration) throws SQLException {
        c.setAutoCommit(false);
        try (Statement st = c.createStatement()) {
            for (String sql : migration.statements()) st.execute(sql);
            st.execute("PRAGMA user_version = " + version);
            c.commit();
            log.info("Esquema actualizado a la versión {}: {}", version, migration.description());
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }
}
