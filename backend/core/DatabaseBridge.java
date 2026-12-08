package core;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * SQLite persistence bridge. The pipe-delimited .txt files in /data remain the
 * primary FOP-constrained data store; every successful save*() call in
 * FileManager mirrors the full table state into data/mula.db so the same
 * records are also queryable with standard SQL (backups, reporting, integrations).
 *
 * The driver jar lives at lib/sqlite-jdbc.jar (org.xerial sqlite-jdbc, public-domain
 * engine + Apache 2.0 driver, no server or credentials required). If the jar is not
 * on the classpath the bridge degrades to a no-op and the .txt files keep working.
 */
public class DatabaseBridge {

    private static final String DB_URL = "jdbc:sqlite:data/mula.db";
    private static boolean driverLoaded = false;
    private static boolean disabled = false;

    private DatabaseBridge() {}

    private static synchronized Connection open() {
        if (disabled) return null;
        try {
            if (!driverLoaded) {
                Class.forName("org.sqlite.JDBC");
                driverLoaded = true;
                System.out.println("[DB] SQLite bridge active — data/mula.db mirrors every save.");
            }
            return DriverManager.getConnection(DB_URL);
        } catch (ClassNotFoundException e) {
            System.out.println("[DB] sqlite-jdbc.jar not on classpath — SQL mirror disabled (.txt files remain primary).");
            disabled = true;
            return null;
        } catch (SQLException e) {
            System.out.println("[DB] Could not open data/mula.db: " + e.getMessage());
            disabled = true;
            return null;
        }
    }

    /** Replaces the whole contents of one table with the current in-memory rows. */
    public static void mirrorTable(String tableName, String[] columnNames, String[][] rows) {
        Connection conn = open();
        if (conn == null) return;
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("DROP TABLE IF EXISTS " + tableName);
            StringBuilder cols = new StringBuilder();
            for (int i = 0; i < columnNames.length; i++) {
                if (i > 0) cols.append(", ");
                cols.append("\"").append(columnNames[i]).append("\" TEXT");
            }
            st.executeUpdate("CREATE TABLE " + tableName + " (" + cols + ")");
        } catch (SQLException e) {
            System.out.println("[DB] Schema update failed for " + tableName + ": " + e.getMessage());
            return;
        }
        String insert = "INSERT INTO " + tableName + " VALUES (" + placeholders(columnNames.length) + ")";
        try (PreparedStatement ps = conn.prepareStatement(insert)) {
            for (String[] row : rows) {
                for (int i = 0; i < columnNames.length; i++) {
                    ps.setString(i + 1, i < row.length ? row[i] : "");
                }
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            System.out.println("[DB] Insert failed for " + tableName + ": " + e.getMessage());
        }
    }

    private static String placeholders(int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append(",");
            sb.append("?");
        }
        return sb.toString();
    }
}
