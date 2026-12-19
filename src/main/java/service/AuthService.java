package service;

import model.User;
import model.Admin;

public class AuthService {
    private UserService userService;
    
    public AuthService(UserService userService) {
        this.userService = userService;
    }
    
    public User login(String username, String password) {
        User user = userService.getUser(username);
        if (user != null && user.login(username, password)) {
            System.out.println("Login successful! Welcome " + username);
            return user;
        }
        System.out.println("Invalid username or password!");
        return null;
    }
    
    public boolean isAdmin(User user) {
        return user instanceof Admin;
    }
}