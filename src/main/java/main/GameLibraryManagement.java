package main;

import model.*;
import service.*;
import database.DatabaseManager;
import java.util.Scanner;
import java.util.ArrayList;

public class GameLibraryManagement {
    private static Scanner scanner = new Scanner(System.in);
    private static GameService gameService;
    private static UserService userService;
    private static AuthService authService;
    private static User currentUser = null;
    
    public static void main(String[] args) {
        System.out.println("Initializing database...");
        DatabaseManager.initializeDatabase();
        
        gameService = new GameService();
        userService = new UserService();
        authService = new AuthService(userService);
        
        System.out.println("==========================================");
        System.out.println("    GAME LIBRARY MANAGEMENT SYSTEM");
        System.out.println("    (Database Version)");
        System.out.println("==========================================");
        showMainMenu();
    }
    
    private static void showMainMenu() {
        while (true) {
            System.out.println("\n=== MAIN MENU ===");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");
            
            int choice = getIntInput();
            
            switch (choice) {
                case 1:
                    login();
                    break;
                case 2:
                    register();
                    break;
                case 3:
                    System.out.println("Thank you for using Game Library System! Goodbye!");
                    return;
                default:
                    System.out.println("Invalid choice! Please try again.");
            }
        }
    }
    
    private static void login() {
        System.out.print("Enter username: ");
        String username = scanner.nextLine();
        System.out.print("Enter password: ");
        String password = scanner.nextLine();
        
        currentUser = authService.login(username, password);
        
        if (currentUser != null) {
            if (authService.isAdmin(currentUser)) {
                showAdminMenu();
            } else {
                showUserMenu();
            }
        }
    }
    
    private static void register() {
        System.out.print("Enter username: ");
        String username = scanner.nextLine();
        
        if (userService.userExists(username)) {
            System.out.println("Username already exists!");
            return;
        }
        
        System.out.print("Enter password: ");
        String password = scanner.nextLine();
        System.out.print("Enter email: ");
        String email = scanner.nextLine();
        
        User newUser = new User(username, password, email);
        userService.addUser(newUser);
        System.out.println("Registration successful! You can now login.");
    }
    
    private static void showAdminMenu() {
        while (true) {
            System.out.println("\n=== ADMIN MENU ===");
            System.out.println("1. Add Game");
            System.out.println("2. Delete Game");
            System.out.println("3. View All Games");
            System.out.println("4. View All Users");
            System.out.println("5. Delete User");
            System.out.println("6. Logout");
            System.out.print("Choose an option: ");
            
            int choice = getIntInput();
            
            switch (choice) {
                case 1:
                    addGame();
                    break;
                case 2:
                    deleteGame();
                    break;
                case 3:
                    gameService.displayAllGames();
                    break;
                case 4:
                    userService.displayAllUsers();
                    break;
                case 5:
                    deleteUser();
                    break;
                case 6:
                    currentUser.logout();
                    currentUser = null;
                    return;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
    
    private static void showUserMenu() {
        while (true) {
            System.out.println("\n=== USER MENU ===");
            System.out.println("1. View All Games");
            System.out.println("2. View My Library");
            System.out.println("3. Purchase Game");
            System.out.println("4. Download & Install Game");
            System.out.println("5. Uninstall Game");
            System.out.println("6. View Installed Games");
            System.out.println("7. View My Information");
            System.out.println("8. Modify My Information");
            System.out.println("9. View My Transactions");
            System.out.println("10. Logout");
            System.out.print("Choose an option: ");
            
            int choice = getIntInput();
            
            switch (choice) {
                case 1:
                    gameService.displayAllGames();
                    break;
                case 2:
                    viewUserLibrary();
                    break;
                case 3:
                    purchaseGame();
                    break;
                case 4:
                    downloadAndInstallGame();
                    break;
                case 5:
                    uninstallGame();
                    break;
                case 6:
                    GameFileManager.displayInstalledGames(currentUser.getUsername());
                    break;
                case 7:
                    viewUserInfo();
                    break;
                case 8:
                    modifyUserInfo();
                    break;
                case 9:
                    viewUserTransactions();
                    break;
                case 10:
                    currentUser.logout();
                    currentUser = null;
                    return;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
    
    private static void addGame() {
        System.out.print("Enter Game ID: ");
        String gameId = scanner.nextLine();
        
        if (gameService.gameExists(gameId)) {
            System.out.println("Game ID already exists!");
            return;
        }
        
        System.out.print("Enter Game Title: ");
        String title = scanner.nextLine();
        System.out.print("Enter Genre: ");
        String genre = scanner.nextLine();
        System.out.print("Enter Price: ");
        double price = getDoubleInput();
        System.out.print("Enter Description: ");
        String description = scanner.nextLine();
        
        Game newGame = new Game(gameId, title, genre, price, description);
        gameService.addGame(newGame);
    }
    
    private static void deleteGame() {
        gameService.displayAllGames();
        System.out.print("Enter Game ID to delete: ");
        String gameId = scanner.nextLine();
        gameService.deleteGame(gameId);
    }
    
    private static void deleteUser() {
        userService.displayAllUsers();
        System.out.print("Enter username to delete: ");
        String username = scanner.nextLine();
        
        if (username.equals(currentUser.getUsername())) {
            System.out.println("You cannot delete your own account!");
            return;
        }
        
        userService.deleteUser(username);
    }
    
    private static void viewUserLibrary() {
        Library library = userService.getUserLibrary(currentUser.getUsername());
        library.displayLibrary();
    }
    
    private static void purchaseGame() {
        gameService.displayAllGames();
        System.out.print("Enter Game ID to purchase: ");
        String gameId = scanner.nextLine();
        
        Game game = gameService.getGame(gameId);
        if (game != null) {
            Library library = userService.getUserLibrary(currentUser.getUsername());
            
            
            boolean alreadyOwned = false;
            for (Game g : library.getGames()) {
                if (g.getGameId().equals(gameId)) {
                    alreadyOwned = true;
                    break;
                }
            }
            
            if (alreadyOwned) {
                System.out.println("You already own this game!");
                return;
            }
            
            
            userService.addGameToLibrary(currentUser.getUsername(), gameId);
            
            
            Transaction transaction = new Transaction(
                Transaction.generateId(),
                currentUser.getUsername(),
                gameId,
                game.getPrice()
            );
            userService.addTransaction(transaction);
            
            System.out.println("Game purchased successfully!");
            System.out.println("Transaction: " + transaction);
            
            
            library.addGame(game);
        } else {
            System.out.println("Game not found!");
        }
    }
    
    private static void viewUserInfo() {
        System.out.println("\n=== My Information ===");
        System.out.println("Username: " + currentUser.getUsername());
        System.out.println("Email: " + currentUser.getEmail());
        
        Library library = userService.getUserLibrary(currentUser.getUsername());
        int totalGames = library.getGames().size();
        
       
        int installedGames = 0;
        for (Game game : library.getGames()) {
            if (userService.isGameInstalled(currentUser.getUsername(), game.getGameId())) {
                installedGames++;
            }
        }
        
        System.out.println("Games in Library: " + totalGames);
        System.out.println("Games Installed: " + installedGames + " / " + totalGames);
    }
    
    private static void modifyUserInfo() {
        System.out.println("\nCurrent email: " + currentUser.getEmail());
        System.out.print("Enter new email: ");
        String newEmail = scanner.nextLine();

        String newPassword = currentUser.getPassword();
        System.out.print("Do you want to change password? (y/n): ");
        String choice = scanner.nextLine();
        if (choice.equalsIgnoreCase("y")) {
            System.out.print("Enter new password: ");
            newPassword = scanner.nextLine();
        }

        String previousEmail = currentUser.getEmail();
        String previousPassword = currentUser.getPassword();
        currentUser.setEmail(newEmail);
        currentUser.setPassword(newPassword);

        if (userService.updateUser(currentUser)) {
            System.out.println("Profile updated successfully!");
        } else {
            currentUser.setEmail(previousEmail);
            currentUser.setPassword(previousPassword);
            System.out.println("Unable to update profile.");
        }
    }
    
    private static void viewUserTransactions() {
        ArrayList<Transaction> transactions = userService.getUserTransactions(currentUser.getUsername());
        System.out.println("\n=== My Transactions ===");
        if (transactions.isEmpty()) {
            System.out.println("No transactions found.");
        } else {
            for (Transaction transaction : transactions) {
                System.out.println(transaction);
            }
        }
    }
    
    private static int getIntInput() {
        while (true) {
            try {
                return Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.print("Invalid input! Please enter a number: ");
            }
        }
    }
    
    private static double getDoubleInput() {
        while (true) {
            try {
                return Double.parseDouble(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.print("Invalid input! Please enter a valid price: ");
            }
        }
    }
    private static void downloadAndInstallGame() {
        
        Library library = userService.getUserLibrary(currentUser.getUsername());
        library.displayLibrary();
        
        if (library.getGames().isEmpty()) {
            System.out.println("Your library is empty. Purchase games first!");
            return;
        }
        
        System.out.print("Enter Game ID to download and install: ");
        String gameId = scanner.nextLine();
        
        
        boolean ownsGame = false;
        Game selectedGame = null;
        for (Game game : library.getGames()) {
            if (game.getGameId().equals(gameId)) {
                ownsGame = true;
                selectedGame = game;
                break;
            }
        }
        
        if (!ownsGame) {
            System.out.println("You don't own this game! Purchase it first.");
            return;
        }
        
       
        if (userService.isGameInstalled(currentUser.getUsername(), gameId)) {
            System.out.println("Game is already installed!");
            System.out.println("Install path: " + userService.getInstallPath(currentUser.getUsername(), gameId));
            return;
        }
        
        
        System.out.print("Download " + selectedGame.getTitle() + "? (y/n): ");
        String confirm = scanner.nextLine();
        
        if (confirm.equalsIgnoreCase("y")) {
            System.out.println("Downloading " + selectedGame.getTitle() + "...");
            System.out.println("Creating game files...");
            
           
            GameFileManager.downloadAndInstallGame(currentUser.getUsername(), selectedGame);
        } else {
            System.out.println("Download cancelled.");
        }
    }

    private static void uninstallGame() {
        
        GameFileManager.displayInstalledGames(currentUser.getUsername());
        
        System.out.print("Enter Game ID to uninstall: ");
        String gameId = scanner.nextLine();
        
        
        if (!userService.isGameInstalled(currentUser.getUsername(), gameId)) {
            System.out.println("Game is not installed!");
            return;
        }
        
        Game game = gameService.getGame(gameId);
        if (game == null) {
            System.out.println("Game not found!");
            return;
        }
        
       
        System.out.print("Uninstall " + game.getTitle() + "? This will delete game files. (y/n): ");
        String confirm = scanner.nextLine();
        
        if (confirm.equalsIgnoreCase("y")) {
            System.out.println("Uninstalling " + game.getTitle() + "...");
            GameFileManager.uninstallGame(currentUser.getUsername(), gameId);
        } else {
            System.out.println("Uninstall cancelled.");
        }
    }
}