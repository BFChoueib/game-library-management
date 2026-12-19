package service;

import model.Game;
import database.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;

public class GameService {
    
    public void addGame(Game game) {
        String sql = "INSERT INTO games(game_id, title, genre, price, description) VALUES(?,?,?,?,?)";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, game.getGameId());
            pstmt.setString(2, game.getTitle());
            pstmt.setString(3, game.getGenre());
            pstmt.setDouble(4, game.getPrice());
            pstmt.setString(5, game.getDescription());
            pstmt.executeUpdate();
            
            System.out.println("Game '" + game.getTitle() + "' added to database!");
            
        } catch (SQLException e) {
            System.out.println("Error adding game: " + e.getMessage());
        }
    }
    
    public void deleteGame(String gameId) {
        String sql = "DELETE FROM games WHERE game_id = ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, gameId);
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                System.out.println("Game with ID '" + gameId + "' deleted from database!");
            } else {
                System.out.println("Game with ID '" + gameId + "' not found!");
            }
            
        } catch (SQLException e) {
            System.out.println("Error deleting game: " + e.getMessage());
        }
    }
    
    public Game getGame(String gameId) {
        String sql = "SELECT * FROM games WHERE game_id = ?";
        Game game = null;
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, gameId);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                game = new Game(
                    rs.getString("game_id"),
                    rs.getString("title"),
                    rs.getString("genre"),
                    rs.getDouble("price"),
                    rs.getString("description")
                );
            }
            
        } catch (SQLException e) {
            System.out.println("Error getting game: " + e.getMessage());
        }
        return game;
    }
    
    public ArrayList<Game> getAllGames() {
        ArrayList<Game> games = new ArrayList<>();
        String sql = "SELECT * FROM games ORDER BY title";
        
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                Game game = new Game(
                    rs.getString("game_id"),
                    rs.getString("title"),
                    rs.getString("genre"),
                    rs.getDouble("price"),
                    rs.getString("description")
                );
                games.add(game);
            }
        } catch (SQLException e) {
            System.out.println("Error getting games: " + e.getMessage());
        }
        return games;
    }
    
    public void displayAllGames() {
        ArrayList<Game> gameList = getAllGames();
        System.out.println("\n=== Available Games ===");
        if (gameList.isEmpty()) {
            System.out.println("No games available.");
        } else {
            for (int i = 0; i < gameList.size(); i++) {
                System.out.println((i + 1) + ". " + gameList.get(i));
            }
        }
    }
    
    public boolean gameExists(String gameId) {
        return getGame(gameId) != null;
    }
}