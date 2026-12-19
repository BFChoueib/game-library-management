package service;

import database.DatabaseManager;
import model.Game;
import model.Library;
import model.Transaction;
import model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameLibraryServiceTest {

    @TempDir
    Path tempDir;

    private String previousDbPath;
    private String previousInstallationsPath;

    @BeforeEach
    void setUp() {
        previousDbPath = System.getProperty(DatabaseManager.DB_PATH_PROPERTY);
        previousInstallationsPath = System.getProperty(GameFileManager.INSTALLATIONS_PROPERTY);

        String dbPath = tempDir.resolve("test.db").toAbsolutePath().toString().replace('\\', '/');
        System.setProperty(DatabaseManager.DB_PATH_PROPERTY, dbPath);

        String installPath = tempDir.resolve("installations").toAbsolutePath().toString().replace('\\', '/');
        System.setProperty(GameFileManager.INSTALLATIONS_PROPERTY, installPath);

        DatabaseManager.initializeDatabase();
    }

    @AfterEach
    void tearDown() {
        restoreProperty(DatabaseManager.DB_PATH_PROPERTY, previousDbPath);
        restoreProperty(GameFileManager.INSTALLATIONS_PROPERTY, previousInstallationsPath);
    }

    @Test
    void registeredUsersCanLogInAndRolesAreDistinguished() {
        UserService userService = new UserService();
        AuthService authService = new AuthService(userService);

        User admin = authService.login("admin", "admin123");
        assertNotNull(admin);
        assertTrue(authService.isAdmin(admin));

        User john = authService.login("john", "password123");
        assertNotNull(john);
        assertFalse(authService.isAdmin(john));

        userService.addUser(new User("sara", "sara123", "sara@example.com"));
        User sara = authService.login("sara", "sara123");
        assertNotNull(sara);
        assertEquals("sara@example.com", sara.getEmail());
        assertFalse(authService.isAdmin(sara));

        assertNull(authService.login("sara", "wrong-password"));
    }

    @Test
    void adminCanAddAndDeleteGames() {
        GameService gameService = new GameService();
        Game hades = new Game("G099", "Hades", "Action", 24.99, "Roguelike dungeon crawler");

        gameService.addGame(hades);
        assertTrue(gameService.gameExists("G099"));
        assertEquals("Hades", gameService.getGame("G099").getTitle());
        assertEquals(6, gameService.getAllGames().size());

        gameService.deleteGame("G099");
        assertFalse(gameService.gameExists("G099"));
        assertEquals(5, gameService.getAllGames().size());
    }

    @Test
    void purchasedGameAppearsOnceInLibraryAndInTransactionHistory() {
        UserService userService = new UserService();
        String gameId = "G003";

        userService.addGameToLibrary("john", gameId);
        userService.addGameToLibrary("john", gameId);

        Library library = userService.getUserLibrary("john");
        long copies = library.getGames().stream()
            .filter(game -> game.getGameId().equals(gameId))
            .count();
        assertEquals(1, copies);
        assertEquals(3, library.getGames().size());

        Transaction transaction = new Transaction(Transaction.generateId(), "john", gameId, 14.99);
        userService.addTransaction(transaction);

        ArrayList<Transaction> transactions = userService.getUserTransactions("john");
        assertEquals(3, transactions.size());

        Transaction stored = transactions.stream()
            .filter(item -> item.getTransactionId().equals(transaction.getTransactionId()))
            .findFirst()
            .orElseThrow();

        assertEquals("G003", stored.getGameId());
        assertEquals(14.99, stored.getAmount(), 0.001);
        assertNotNull(stored.getTransactionDate());
        long ageMs = Math.abs(System.currentTimeMillis() - stored.getTransactionDate().getTime());
        assertTrue(ageMs < 5 * 60 * 1000, "Stored transaction date should be close to the purchase time");
    }

    @Test
    void generatedTransactionIdsAreUniqueAndFitTheColumn() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            String id = Transaction.generateId();
            assertTrue(id.matches("T[0-9A-F]{12}"));
            assertTrue(id.length() <= 20);
            ids.add(id);
        }
        assertEquals(200, ids.size());
    }

    @Test
    void profileEmailAndPasswordUpdatesArePersisted() {
        UserService userService = new UserService();
        AuthService authService = new AuthService(userService);

        User john = userService.getUser("john");
        john.setEmail("john.new@example.com");
        john.setPassword("newpass456");

        assertTrue(userService.updateUser(john));

        User reloaded = userService.getUser("john");
        assertEquals("john.new@example.com", reloaded.getEmail());
        assertEquals("newpass456", reloaded.getPassword());

        assertNotNull(authService.login("john", "newpass456"));
        assertNull(authService.login("john", "password123"));
    }

    @Test
    void installingAndUninstallingCreatesAndRemovesLocalGameFiles() throws IOException {
        UserService userService = new UserService();
        GameService gameService = new GameService();
        String gameId = "G003";

        userService.addGameToLibrary("john", gameId);
        Game game = gameService.getGame(gameId);
        assertNotNull(game);

        String installPath = GameFileManager.downloadAndInstallGame("john", game);
        assertNotNull(installPath);

        Path gameDir = Paths.get(installPath);
        assertTrue(Files.isDirectory(gameDir));
        assertTrue(Files.isRegularFile(gameDir.resolve("Stardew_Valley.exe")));
        assertTrue(Files.isRegularFile(gameDir.resolve("README.txt")));
        assertTrue(Files.isRegularFile(gameDir.resolve("config.ini")));

        try (Stream<Path> files = Files.list(gameDir)) {
            long saveFiles = files
                .filter(path -> path.getFileName().toString().matches("save_game_\\d+\\.sav"))
                .count();
            assertTrue(saveFiles >= 1 && saveFiles <= 5);
        }

        assertTrue(userService.isGameInstalled("john", gameId));
        assertEquals(installPath, userService.getInstallPath("john", gameId));

        assertTrue(GameFileManager.uninstallGame("john", gameId));
        assertFalse(Files.exists(gameDir));
        assertFalse(userService.isGameInstalled("john", gameId));
        assertNull(userService.getInstallPath("john", gameId));
        assertFalse(GameFileManager.uninstallGame("john", gameId));
    }

    private static void restoreProperty(String key, String previousValue) {
        if (previousValue == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, previousValue);
        }
    }
}
