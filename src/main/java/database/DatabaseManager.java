package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseManager {
    public static final String DB_PATH_PROPERTY = "gamelibrary.db";
    private static final String DEFAULT_DB_PATH = "game_library.db";

    private DatabaseManager() {
    }

    /**
     * Returns the SQLite database file path.
     *
     * Defaults to {@code game_library.db} in the current working directory.
     * It can be overridden with {@code -Dgamelibrary.db=/path/to/file.db}.
     */
    public static String databasePath() {
        String configured = System.getProperty(DB_PATH_PROPERTY, DEFAULT_DB_PATH);
        if (configured == null || configured.isBlank()) {
            configured = DEFAULT_DB_PATH;
        }
        return configured.trim().replace('\\', '/');
    }

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found.", e);
        }

        Connection connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath());
        try (Statement statement = connection.createStatement()) {
            // SQLite disables foreign-key checks per connection by default.
            statement.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException e) {
            try {
                connection.close();
            } catch (SQLException ignored) {
                // Nothing else we can do here; the original error is more useful.
            }
            throw e;
        }
        return connection;
    }

    public static void initializeDatabase() {
        createUsersTable();
        createGamesTable();
        createLibrariesTable();
        createTransactionsTable();
        insertSampleData();
        System.out.println("Database initialized successfully!");
    }

    private static void createUsersTable() {
        String sql = "CREATE TABLE IF NOT EXISTS users (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "username VARCHAR(50) UNIQUE NOT NULL," +
                     "password VARCHAR(100) NOT NULL," +
                     "email VARCHAR(100) NOT NULL," +
                     "user_type VARCHAR(10) DEFAULT 'USER'" +
                     ");";
        executeSQL(sql);
    }

    private static void createGamesTable() {
        String sql = "CREATE TABLE IF NOT EXISTS games (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "game_id VARCHAR(10) UNIQUE NOT NULL," +
                     "title VARCHAR(100) NOT NULL," +
                     "genre VARCHAR(50) NOT NULL," +
                     "price DECIMAL(10,2) NOT NULL," +
                     "description TEXT" +
                     ");";
        executeSQL(sql);
    }

    private static void createLibrariesTable() {
        String sql = "CREATE TABLE IF NOT EXISTS libraries (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "user_id INTEGER NOT NULL," +
                     "game_id VARCHAR(10) NOT NULL," +
                     "purchase_date DATETIME DEFAULT CURRENT_TIMESTAMP," +
                     "is_installed BOOLEAN DEFAULT 0," +
                     "install_path VARCHAR(255)," +
                     "UNIQUE (user_id, game_id)," +
                     "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                     "FOREIGN KEY (game_id) REFERENCES games(game_id) ON DELETE CASCADE" +
                     ");";
        executeSQL(sql);
    }

    private static void createTransactionsTable() {
        String sql = "CREATE TABLE IF NOT EXISTS transactions (" +
                     "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                     "transaction_id VARCHAR(20) UNIQUE NOT NULL," +
                     "user_id INTEGER NOT NULL," +
                     "game_id VARCHAR(10) NOT NULL," +
                     "amount DECIMAL(10,2) NOT NULL," +
                     "transaction_date DATETIME DEFAULT CURRENT_TIMESTAMP," +
                     "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE," +
                     "FOREIGN KEY (game_id) REFERENCES games(game_id) ON DELETE CASCADE" +
                     ");";
        executeSQL(sql);
    }

    private static void insertSampleData() {
        // Demo accounts. These credentials are for local coursework use only.
        String adminSQL = "INSERT OR IGNORE INTO users (username, password, email, user_type) " +
                          "VALUES ('admin', 'admin123', 'admin@gamelibrary.com', 'ADMIN')";
        executeSQL(adminSQL);

        String userSQL = "INSERT OR IGNORE INTO users (username, password, email) " +
                         "VALUES ('john', 'password123', 'john@email.com')";
        executeSQL(userSQL);

        String[] gamesSQL = {
            "INSERT OR IGNORE INTO games (game_id, title, genre, price, description) VALUES ('G001', 'The Witcher 3', 'RPG', 29.99, 'Open world RPG adventure')",
            "INSERT OR IGNORE INTO games (game_id, title, genre, price, description) VALUES ('G002', 'Counter Strike 2', 'FPS', 0.00, 'Competitive shooter')",
            "INSERT OR IGNORE INTO games (game_id, title, genre, price, description) VALUES ('G003', 'Stardew Valley', 'Simulation', 14.99, 'Farming simulator')",
            "INSERT OR IGNORE INTO games (game_id, title, genre, price, description) VALUES ('G004', 'Minecraft', 'Sandbox', 26.95, 'Creative building game')",
            "INSERT OR IGNORE INTO games (game_id, title, genre, price, description) VALUES ('G005', 'Grand Theft Auto V', 'Action', 29.99, 'Open world action')"
        };

        for (String sql : gamesSQL) {
            executeSQL(sql);
        }

        // The UNIQUE(user_id, game_id) constraint makes this seed idempotent.
        String[] librarySQL = {
            "INSERT OR IGNORE INTO libraries (user_id, game_id) SELECT u.id, 'G002' FROM users u WHERE u.username = 'john'",
            "INSERT OR IGNORE INTO libraries (user_id, game_id) SELECT u.id, 'G004' FROM users u WHERE u.username = 'john'"
        };

        for (String sql : librarySQL) {
            executeSQL(sql);
        }

        String[] transactionSQL = {
            "INSERT OR IGNORE INTO transactions (transaction_id, user_id, game_id, amount) SELECT 'T001', u.id, 'G002', 0.00 FROM users u WHERE u.username = 'john'",
            "INSERT OR IGNORE INTO transactions (transaction_id, user_id, game_id, amount) SELECT 'T002', u.id, 'G004', 26.95 FROM users u WHERE u.username = 'john'"
        };

        for (String sql : transactionSQL) {
            executeSQL(sql);
        }
    }

    private static void executeSQL(String sql) {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException("Database initialization failed: " + e.getMessage(), e);
        }
    }

    public static void testConnection() {
        System.out.println("Testing database connection...");
        try (Connection conn = getConnection()) {
            if (conn != null) {
                System.out.println("[OK] Database connected successfully!");
                System.out.println("[OK] Database file: " + databasePath());

                java.sql.DatabaseMetaData meta = conn.getMetaData();
                ResultSet tables = meta.getTables(null, null, "users", null);
                if (tables.next()) {
                    System.out.println("[OK] Database tables created successfully!");
                }
            }
        } catch (SQLException e) {
            System.out.println("[ERROR] Connection failed: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        testConnection();
        initializeDatabase();
    }
}
