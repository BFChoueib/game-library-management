package service;

import model.Game;
import model.User;
import model.Admin;
import model.Library;
import model.Transaction;
import database.DatabaseManager;
import java.sql.*;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.TimeZone;

public class UserService {
    
    public void addUser(User user) {
        String sql = "INSERT INTO users(username, password, email) VALUES(?,?,?)";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, user.getUsername());
            pstmt.setString(2, user.getPassword());
            pstmt.setString(3, user.getEmail());
            pstmt.executeUpdate();
            
            System.out.println("User '" + user.getUsername() + "' added to database!");
            
        } catch (SQLException e) {
            System.out.println("Error adding user: " + e.getMessage());
        }
    }
    
    public boolean updateUser(User user) {
        String sql = "UPDATE users SET email = ?, password = ? WHERE username = ?";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, user.getEmail());
            pstmt.setString(2, user.getPassword());
            pstmt.setString(3, user.getUsername());
            return pstmt.executeUpdate() > 0;

        } catch (SQLException e) {
            System.out.println("Error updating user: " + e.getMessage());
            return false;
        }
    }

    public void deleteUser(String username) {
        String sql = "DELETE FROM users WHERE username = ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            int affectedRows = pstmt.executeUpdate();
            
            if (affectedRows > 0) {
                System.out.println("User '" + username + "' deleted from database!");
            } else {
                System.out.println("User '" + username + "' not found!");
            }
            
        } catch (SQLException e) {
            System.out.println("Error deleting user: " + e.getMessage());
        }
    }
    
    public User getUser(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        User user = null;
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                String userType = rs.getString("user_type");
                if ("ADMIN".equals(userType)) {
                    user = new Admin(
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getString("email"),
                        "A" + rs.getInt("id")
                    );
                } else {
                    user = new User(
                        rs.getString("username"),
                        rs.getString("password"),
                        rs.getString("email")
                    );
                }
            }
            
        } catch (SQLException e) {
            System.out.println("Error getting user: " + e.getMessage());
        }
        return user;
    }
    
    public Library getUserLibrary(String username) {
        Library library = new Library(username);
        String sql = "SELECT g.* FROM games g " +
                     "JOIN libraries l ON g.game_id = l.game_id " +
                     "JOIN users u ON l.user_id = u.id " +
                     "WHERE u.username = ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                Game game = new Game(
                    rs.getString("game_id"),
                    rs.getString("title"),
                    rs.getString("genre"),
                    rs.getDouble("price"),
                    rs.getString("description")
                );
                library.addGame(game);
            }
            
        } catch (SQLException e) {
            System.out.println("Error getting user library: " + e.getMessage());
        }
        return library;
    }
    
    public void addGameToLibrary(String username, String gameId) {
        String sql = "INSERT OR IGNORE INTO libraries (user_id, game_id) " +
                     "SELECT u.id, ? FROM users u WHERE u.username = ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, gameId);
            pstmt.setString(2, username);
            pstmt.executeUpdate();
            
        } catch (SQLException e) {
            System.out.println("Error adding game to library: " + e.getMessage());
        }
    }
    
    public void addTransaction(Transaction transaction) {
        String sql = "INSERT INTO transactions (transaction_id, user_id, game_id, amount) " +
                     "SELECT ?, u.id, ?, ? FROM users u WHERE u.username = ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, transaction.getTransactionId());
            pstmt.setString(2, transaction.getGameId());
            pstmt.setDouble(3, transaction.getAmount());
            pstmt.setString(4, transaction.getUsername());
            pstmt.executeUpdate();
            
        } catch (SQLException e) {
            System.out.println("Error adding transaction: " + e.getMessage());
        }
    }
    
    public ArrayList<Transaction> getUserTransactions(String username) {
        ArrayList<Transaction> transactions = new ArrayList<>();
        String sql = "SELECT t.* FROM transactions t " +
                     "JOIN users u ON t.user_id = u.id " +
                     "WHERE u.username = ? ORDER BY t.transaction_date DESC";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                // SQLite CURRENT_TIMESTAMP stores UTC; interpret it as UTC so
                // the displayed date matches the local time of the purchase.
                Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
                Transaction transaction = new Transaction(
                    rs.getString("transaction_id"),
                    username,
                    rs.getString("game_id"),
                    rs.getDouble("amount"),
                    rs.getTimestamp("transaction_date", utc)
                );
                transactions.add(transaction);
            }
            
        } catch (SQLException e) {
            System.out.println("Error getting transactions: " + e.getMessage());
        }
        return transactions;
    }
    
    public boolean userExists(String username) {
        return getUser(username) != null;
    }
    
    public void displayAllUsers() {
        String sql = "SELECT username, email, user_type FROM users ORDER BY username";
        
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            System.out.println("\n=== Registered Users ===");
            int i = 1;
            while (rs.next()) {
                String userType = rs.getString("user_type");
                String typeDisplay = "ADMIN".equals(userType) ? "Admin" : "User";
                System.out.println(i + ". " + rs.getString("username") + 
                                 " (" + typeDisplay + ") - " + rs.getString("email"));
                i++;
            }
            if (i == 1) {
                System.out.println("No users registered.");
            }
        } catch (SQLException e) {
            System.out.println("Error getting users: " + e.getMessage());
        }
    }
    
 // Add to UserService class
    public boolean isGameInstalled(String username, String gameId) {
        String sql = "SELECT is_installed FROM libraries l " +
                     "JOIN users u ON l.user_id = u.id " +
                     "WHERE u.username = ? AND l.game_id = ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            pstmt.setString(2, gameId);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getBoolean("is_installed");
            }
            
        } catch (SQLException e) {
            System.out.println("Error checking installation: " + e.getMessage());
        }
        return false;
    }

    public String getInstallPath(String username, String gameId) {
        String sql = "SELECT install_path FROM libraries l " +
                     "JOIN users u ON l.user_id = u.id " +
                     "WHERE u.username = ? AND l.game_id = ?";
        
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, username);
            pstmt.setString(2, gameId);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                return rs.getString("install_path");
            }
            
        } catch (SQLException e) {
            System.out.println("Error getting install path: " + e.getMessage());
        }
        return null;
    }
}
