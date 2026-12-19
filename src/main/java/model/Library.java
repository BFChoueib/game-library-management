package model;

import java.util.ArrayList;

public class Library {
    private String ownerUsername;
    private ArrayList<Game> games;
    
    public Library(String ownerUsername) {
        this.ownerUsername = ownerUsername;
        this.games = new ArrayList<>();
    }
    
    public String getOwnerUsername() { return ownerUsername; }
    
    public void addGame(Game game) {
        games.add(game);
    }
    
    public void removeGame(String gameId) {
        games.removeIf(game -> game.getGameId().equals(gameId));
    }
    
    public ArrayList<Game> getGames() {
        return new ArrayList<>(games);
    }
    
    public void displayLibrary() {
        System.out.println("\n=== " + ownerUsername + "'s Game Library ===");
        if (games.isEmpty()) {
            System.out.println("Your library is empty. Purchase some games!");
        } else {
            for (int i = 0; i < games.size(); i++) {
                System.out.println((i + 1) + ". " + games.get(i));
            }
        }
    }
}