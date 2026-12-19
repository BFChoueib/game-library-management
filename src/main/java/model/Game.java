package model;

public class Game {
    private String gameId;
    private String title;
    private String genre;
    private double price;
    private String description;
    
    public Game(String gameId, String title, String genre, double price, String description) {
        this.gameId = gameId;
        this.title = title;
        this.genre = genre;
        this.price = price;
        this.description = description;
    }
    
    public String getGameId() { return gameId; }
    public void setGameId(String gameId) { this.gameId = gameId; }
    
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    
    @Override
    public String toString() {
        return String.format("ID: %-8s | Title: %-20s | Genre: %-12s | Price: $%.2f", 
                           gameId, title, genre, price);
    }
}