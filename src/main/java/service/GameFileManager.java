package service;

import model.Game;
import java.io.*;
import java.nio.file.*;
import java.util.Random;

public class GameFileManager {
    public static final String INSTALLATIONS_PROPERTY = "gamelibrary.installations";
    private static final String DEFAULT_GAMES_FOLDER = "game_installations";

    private static String gamesFolder() {
        String configured = System.getProperty(INSTALLATIONS_PROPERTY, DEFAULT_GAMES_FOLDER);
        if (configured == null || configured.isBlank()) {
            configured = DEFAULT_GAMES_FOLDER;
        }
        configured = configured.trim();
        return (configured.endsWith("/") || configured.endsWith("\\")) ? configured : configured + "/";
    }

    public static String downloadAndInstallGame(String username, Game game) {
        String userFolder = gamesFolder() + username + "/";
        String gameFolder = userFolder + game.getTitle().replace(" ", "_") + "/";
        
        try {
            
            Files.createDirectories(Paths.get(gameFolder));
            
            
            createGameFiles(gameFolder, game);
            
            
            if (!updateGameInstallation(username, game.getGameId(), gameFolder, true)) {
                System.out.println("[ERROR] Game files were created, but installation status could not be saved.");
                return null;
            }
            
            System.out.println("[OK] Game '" + game.getTitle() + "' installed successfully!");
            System.out.println("  Location: " + gameFolder);
            
            return gameFolder;
            
        } catch (IOException e) {
            System.out.println("[ERROR] Error installing game: " + e.getMessage());
            return null;
        }
    }
    
    private static void createGameFiles(String gameFolder, Game game) throws IOException {
        
        String mainFile = gameFolder + game.getTitle().replace(" ", "_") + ".exe";
        writeFile(mainFile, "This is a fake executable for " + game.getTitle() + "\nVersion 1.0\nEnjoy your game!");
        
        
        String readmeFile = gameFolder + "README.txt";
        writeFile(readmeFile, 
            "Game: " + game.getTitle() + "\n" +
            "Genre: " + game.getGenre() + "\n" +
            "Price: $" + game.getPrice() + "\n" +
            "Description: " + game.getDescription() + "\n\n" +
            "System Requirements:\n" +
            "- CPU: Intel i5 or equivalent\n" +
            "- RAM: 8GB minimum\n" +
            "- Storage: 10GB available space\n" +
            "- Graphics: DirectX 11 compatible"
        );
        
        
        String configFile = gameFolder + "config.ini";
        writeFile(configFile,
            "[Graphics]\n" +
            "resolution=1920x1080\n" +
            "fullscreen=true\n" +
            "quality=high\n\n" +
            "[Audio]\n" +
            "master_volume=100\n" +
            "music_volume=80\n" +
            "effects_volume=90"
        );
        
        
        Random rand = new Random();
        int saveCount = rand.nextInt(5) + 1;
        for (int i = 1; i <= saveCount; i++) {
            String saveFile = gameFolder + "save_game_" + i + ".sav";
            writeFile(saveFile, "Save file " + i + " for " + game.getTitle() + "\nPlaytime: " + 
                     rand.nextInt(50) + " hours\nLast saved: " + java.time.LocalDateTime.now());
        }
        
        System.out.println("  Created " + (3 + saveCount) + " game files");
    }
    
    private static void writeFile(String filePath, String content) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write(content);
        }
    }
    
    private static boolean updateGameInstallation(String username, String gameId, String installPath, boolean isInstalled) {
        String sql = "UPDATE libraries SET is_installed = ?, install_path = ? " +
                     "WHERE user_id = (SELECT id FROM users WHERE username = ?) " +
                     "AND game_id = ?";
        
        try (var conn = database.DatabaseManager.getConnection();
             var pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setBoolean(1, isInstalled);
            pstmt.setString(2, installPath);
            pstmt.setString(3, username);
            pstmt.setString(4, gameId);
            return pstmt.executeUpdate() > 0;
            
        } catch (Exception e) {
            System.out.println("Error updating installation status: " + e.getMessage());
            return false;
        }
    }
    
    
    public static boolean uninstallGame(String username, String gameId) {
        String sql = "SELECT install_path FROM libraries l " +
                     "JOIN users u ON l.user_id = u.id " +
                     "WHERE u.username = ? AND l.game_id = ? AND l.is_installed = 1";
        String installPath = null;
        
        // Read the installation path and close the read resources before
        // opening the update connection (SQLite allows one writer at a time).
        try (var conn = database.DatabaseManager.getConnection();
             var pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            pstmt.setString(2, gameId);
            try (var rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    installPath = rs.getString("install_path");
                }
            }
        } catch (Exception e) {
            System.out.println("[ERROR] Error uninstalling game: " + e.getMessage());
            return false;
        }
        
        if (installPath == null) {
            return false;
        }
        
        try {
            deleteFolder(new File(installPath));
            
            if (!updateGameInstallation(username, gameId, null, false)) {
                System.out.println("[ERROR] Game files were removed, but installation status could not be updated.");
                return false;
            }
            
            System.out.println("[OK] Game uninstalled successfully!");
            return true;
        } catch (Exception e) {
            System.out.println("[ERROR] Error uninstalling game: " + e.getMessage());
            return false;
        }
    }
    
    private static void deleteFolder(File folder) {
        if (folder.exists()) {
            File[] files = folder.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteFolder(file);
                    } else {
                        file.delete();
                    }
                }
            }
            folder.delete();
        }
    }
    
    
    public static void displayInstalledGames(String username) {
        String sql = "SELECT g.*, l.install_path FROM games g " +
                     "JOIN libraries l ON g.game_id = l.game_id " +
                     "JOIN users u ON l.user_id = u.id " +
                     "WHERE u.username = ? AND l.is_installed = 1 " +
                     "ORDER BY g.title";
        
        try (var conn = database.DatabaseManager.getConnection();
             var pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            var rs = pstmt.executeQuery();
            
            System.out.println("\n=== Installed Games ===");
            int count = 0;
            while (rs.next()) {
                count++;
                System.out.println(count + ". " + rs.getString("title") + 
                                 " | Path: " + rs.getString("install_path"));
            }
            
            if (count == 0) {
                System.out.println("No games installed. Download some games!");
            }
            
        } catch (Exception e) {
            System.out.println("Error getting installed games: " + e.getMessage());
        }
    }
}