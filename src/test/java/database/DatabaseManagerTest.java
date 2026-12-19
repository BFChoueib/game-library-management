package database;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseManagerTest {

    @TempDir
    Path tempDir;

    private String previousDbPath;

    @BeforeEach
    void setUp() {
        previousDbPath = System.getProperty(DatabaseManager.DB_PATH_PROPERTY);
        useDatabase(tempDir.resolve("test.db"));
        DatabaseManager.initializeDatabase();
    }

    @AfterEach
    void tearDown() {
        restoreDatabasePath(previousDbPath);
    }

    static void useDatabase(Path dbPath) {
        System.setProperty(
            DatabaseManager.DB_PATH_PROPERTY,
            dbPath.toAbsolutePath().toString().replace('\\', '/')
        );
    }

    static void restoreDatabasePath(String previousDbPath) {
        if (previousDbPath == null) {
            System.clearProperty(DatabaseManager.DB_PATH_PROPERTY);
        } else {
            System.setProperty(DatabaseManager.DB_PATH_PROPERTY, previousDbPath);
        }
    }

    @Test
    void initializeDatabaseSeedsExpectedRows() throws SQLException {
        assertEquals(2, count("users"));
        assertEquals(5, count("games"));
        assertEquals(2, count("libraries"));
        assertEquals(2, count("transactions"));
    }

    @Test
    void initializeDatabaseIsIdempotent() throws SQLException {
        DatabaseManager.initializeDatabase();
        DatabaseManager.initializeDatabase();

        assertEquals(2, count("users"));
        assertEquals(5, count("games"));
        assertEquals(2, count("libraries"));
        assertEquals(2, count("transactions"));

        String sql = "SELECT COUNT(*) FROM libraries l " +
                     "JOIN users u ON l.user_id = u.id " +
                     "WHERE u.username = 'john' AND l.game_id = 'G002'";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            rs.next();
            assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    void deletingUserCascadesToLibraryAndTransactions() throws SQLException {
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("DELETE FROM users WHERE username = 'john'");
        }

        assertEquals(1, count("users"));
        assertEquals(0, count("libraries"));
        assertEquals(0, count("transactions"));
        assertEquals(5, count("games"));
    }

    @Test
    void libraryRejectsDuplicateOwnership() {
        String sql = "INSERT INTO libraries (user_id, game_id) " +
                     "SELECT u.id, 'G002' FROM users u WHERE u.username = 'john'";

        assertThrows(SQLException.class, () -> {
            try (Connection conn = DatabaseManager.getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(sql);
            }
        });
    }

    private int count(String table) throws SQLException {
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
