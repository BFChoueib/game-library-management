# Architecture

This document describes the structure of the Game Library Management System, the responsibilities of each class, and the main execution flows.

## 1. Design goals

The project is a console application that demonstrates:

- Object-oriented modelling of users, games, libraries, and transactions.
- A layered package structure with clear responsibilities.
- Reliable persistence with SQLite and JDBC.
- Enforced business rules such as unique ownership and installation state.
- Local file management for a simulated game installation workflow.

The application runs as a single local process. The console layer handles input and output, the service layer coordinates operations, and the database layer creates connections and manages the schema.

## 2. Package responsibilities

| Package | Classes | Responsibility |
|---|---|---|
| `main` | `GameLibraryManagement` | Displays menus, reads console input, and calls service methods |
| `model` | `User`, `Admin`, `Game`, `Library`, `Transaction` | Represents domain data and simple display behaviour |
| `service` | `AuthService`, `UserService`, `GameService`, `GameFileManager` | Implements authentication, catalogue operations, purchases, profile updates, and installation logic |
| `database` | `DatabaseManager` | Opens SQLite connections, enables foreign keys, creates tables, and inserts demo seed data |

Dependency direction:

```text
main  ->  service  ->  database  ->  SQLite
  \         |
   \        +------->  model
    \------> model
```

- `model` classes do not depend on the console, JDBC, or file handling.
- `service` classes own SQL statements and file operations.
- `main` contains no SQL.
- `DatabaseManager` is shared by `UserService`, `GameService`, and `GameFileManager`.

## 3. Class diagram

```mermaid
classDiagram
direction LR

class User {
    -String username
    -String password
    -String email
    +login(username, password) boolean
    +logout() void
    +getUsername() String
    +setUsername(username) void
    +getPassword() String
    +setPassword(password) void
    +getEmail() String
    +setEmail(email) void
}

class Admin {
    -String adminId
    +getAdminId() String
    +setAdminId(adminId) void
}

User <|-- Admin

class Game {
    -String gameId
    -String title
    -String genre
    -double price
    -String description
    +toString() String
}

class Library {
    -String ownerUsername
    -ArrayList~Game~ games
    +addGame(game) void
    +removeGame(gameId) void
    +getGames() ArrayList~Game~
    +displayLibrary() void
}

Library o-- Game

class Transaction {
    -String transactionId
    -String username
    -String gameId
    -Date transactionDate
    -double amount
    +generateId() String
    +toString() String
}

class AuthService {
    -UserService userService
    +login(username, password) User
    +isAdmin(user) boolean
}

class UserService {
    +addUser(user) void
    +updateUser(user) boolean
    +deleteUser(username) void
    +getUser(username) User
    +getUserLibrary(username) Library
    +addGameToLibrary(username, gameId) void
    +addTransaction(transaction) void
    +getUserTransactions(username) ArrayList~Transaction~
    +isGameInstalled(username, gameId) boolean
    +getInstallPath(username, gameId) String
    +displayAllUsers() void
}

class GameService {
    +addGame(game) void
    +deleteGame(gameId) void
    +getGame(gameId) Game
    +getAllGames() ArrayList~Game~
    +displayAllGames() void
    +gameExists(gameId) boolean
}

class GameFileManager {
    +downloadAndInstallGame(username, game) String
    +uninstallGame(username, gameId) boolean
    +displayInstalledGames(username) void
}

class DatabaseManager {
    +databasePath() String
    +getConnection() Connection
    +initializeDatabase() void
    +testConnection() void
}

class GameLibraryManagement {
    -Scanner scanner
    -GameService gameService
    -UserService userService
    -AuthService authService
    -User currentUser
    +main(args) void
}

GameLibraryManagement --> AuthService
GameLibraryManagement --> UserService
GameLibraryManagement --> GameService
GameLibraryManagement --> GameFileManager
AuthService --> UserService
UserService --> DatabaseManager
GameService --> DatabaseManager
GameFileManager --> DatabaseManager
UserService ..> User
UserService ..> Library
UserService ..> Transaction
```

## 4. OOP principles in the code

| Principle | How it is used | Main locations |
|---|---|---|
| Encapsulation | Model fields are private with getters and setters; SQL and file details stay inside services | `model/*`, `service/*` |
| Inheritance | `Admin` extends `User` and adds `adminId` | `model/Admin.java`, `model/User.java` |
| Polymorphism | `AuthService.login` returns a `User` reference that may hold an `Admin`; `isAdmin` checks the runtime type. `Game` and `Transaction` override `toString()` | `AuthService`, `Game`, `Transaction` |
| Abstraction | Service methods expose high-level operations such as `purchase` steps, `addGame`, `updateUser`, and `downloadAndInstallGame` while hiding JDBC and file code | `service/*` |
| Composition | `Library` owns a list of `Game` objects; a `Transaction` stores the related username and game ID | `model/Library.java`, `model/Transaction.java` |
| Separation of concerns | Console menus, domain models, business logic, and database setup live in separate packages | All packages |

The project uses inheritance and runtime polymorphism where they add clarity. It does not define custom interfaces or abstract classes; the service layer is the main abstraction boundary.

## 5. Key execution flows

### 5.1 Startup and database initialization

```mermaid
sequenceDiagram
    actor User
    participant Main as GameLibraryManagement
    participant DB as DatabaseManager
    participant SQLite as SQLite

    User->>Main: Start application
    Main->>DB: initializeDatabase()
    DB->>SQLite: Open connection and enable foreign_keys
    DB->>SQLite: CREATE TABLE IF NOT EXISTS (users, games, libraries, transactions)
    DB->>SQLite: INSERT OR IGNORE demo users, games, library rows, transactions
    DB-->>Main: Initialization complete
    Main->>Main: Create services and show main menu
```

`CREATE TABLE IF NOT EXISTS` and `INSERT OR IGNORE` make startup safe to repeat. The unique constraint on `libraries(user_id, game_id)` and the unique transaction ID prevent duplicate demo rows.

### 5.2 Login and role routing

```mermaid
sequenceDiagram
    actor User
    participant Main as GameLibraryManagement
    participant Auth as AuthService
    participant US as UserService
    participant DB as DatabaseManager

    User->>Main: Enter username and password
    Main->>Auth: login(username, password)
    Auth->>US: getUser(username)
    US->>DB: SELECT * FROM users WHERE username = ?
    DB-->>US: Row or no row
    US-->>Auth: User or Admin object
    Auth->>Auth: user.login(username, password)
    alt Credentials valid
        Auth-->>Main: User object
        Main->>Auth: isAdmin(user)
        alt Admin
            Main->>Main: showAdminMenu()
        else Regular user
            Main->>Main: showUserMenu()
        end
    else Invalid credentials
        Auth-->>Main: null
        Main->>Main: Return to main menu
    end
```

`UserService.getUser` builds an `Admin` when `user_type` is `ADMIN`; otherwise it builds a regular `User`. Menus loop until the user logs out or exits.

### 5.3 Purchasing a game

```mermaid
sequenceDiagram
    actor User
    participant Main as GameLibraryManagement
    participant GS as GameService
    participant US as UserService
    participant DB as DatabaseManager

    User->>Main: Choose Purchase Game and enter game ID
    Main->>GS: getGame(gameId)
    GS->>DB: SELECT * FROM games WHERE game_id = ?
    alt Game not found
        Main-->>User: Game not found
    else Game exists
        Main->>US: getUserLibrary(username)
        US->>DB: Join libraries and games for this user
        alt Already owned
            Main-->>User: You already own this game
        else Not owned
            Main->>US: addGameToLibrary(username, gameId)
            US->>DB: INSERT OR IGNORE INTO libraries
            Main->>Main: Create Transaction with generated ID
            Main->>US: addTransaction(transaction)
            US->>DB: INSERT INTO transactions
            Main-->>User: Purchase confirmation and transaction details
        end
    end
```

A purchase is recorded in two places: the user's library and the transaction history. The console checks ownership before inserting, and the database's unique `(user_id, game_id)` constraint provides a second layer of protection.

### 5.4 Simulated install flow

```mermaid
sequenceDiagram
    actor User
    participant Main as GameLibraryManagement
    participant US as UserService
    participant GFM as GameFileManager
    participant FS as Local file system
    participant DB as DatabaseManager

    User->>Main: Choose Download & Install Game
    Main->>US: getUserLibrary(username)
    Main->>US: isGameInstalled(username, gameId)
    alt Not owned, not in library, or already installed
        Main-->>User: Clear error message
    else Owned and not installed
        User->>Main: Confirm with y
        Main->>GFM: downloadAndInstallGame(username, game)
        GFM->>FS: Create folder and placeholder files
        GFM->>DB: UPDATE libraries SET is_installed = 1, install_path = ?
        GFM-->>Main: Installation folder path
        Main-->>User: Success message and location
    end
```

Files created by the simulated install:

```text
game_installations/
└── <username>/
    └── <Game_Title>/
        ├── <Game_Title>.exe      # plain-text placeholder, not a real executable
        ├── README.txt            # game details and sample requirements
        ├── config.ini            # sample graphics/audio settings
        ├── save_game_1.sav       # one to five generated placeholder saves
        └── ...
```

The title is used as a folder name with spaces replaced by underscores. The number of save files is random between 1 and 5.

### 5.5 Uninstall flow

```mermaid
sequenceDiagram
    actor User
    participant Main as GameLibraryManagement
    participant GFM as GameFileManager
    participant FS as Local file system
    participant DB as DatabaseManager

    User->>Main: Choose Uninstall Game and enter game ID
    Main->>GFM: displayInstalledGames(username)
    Main->>Main: Check isGameInstalled(username, gameId)
    User->>Main: Confirm with y
    Main->>GFM: uninstallGame(username, gameId)
    GFM->>DB: SELECT install_path for installed game
    DB-->>GFM: Path
    GFM->>FS: Delete game folder recursively
    GFM->>DB: UPDATE libraries SET is_installed = 0, install_path = NULL
    GFM-->>Main: true
    Main-->>User: Uninstalled confirmation
```

The read query is closed before the update runs. This avoids holding a SQLite read transaction open while a second connection tries to write, which would otherwise produce `SQLITE_BUSY`.

### 5.6 Profile update flow

```mermaid
sequenceDiagram
    actor User
    participant Main as GameLibraryManagement
    participant US as UserService
    participant DB as DatabaseManager

    User->>Main: Enter new email and optionally a new password
    Main->>Main: Update currentUser object
    Main->>US: updateUser(currentUser)
    US->>DB: UPDATE users SET email = ?, password = ? WHERE username = ?
    alt Update succeeded
        US-->>Main: true
        Main-->>User: Profile updated successfully
    else Update failed
        US-->>Main: false
        Main->>Main: Restore previous values in currentUser
        Main-->>User: Unable to update profile
    end
```

## 6. Data access and error handling

- Every database operation opens a connection with `DatabaseManager.getConnection()` and enables `PRAGMA foreign_keys = ON`.
- SQL statements use `PreparedStatement` parameters whenever user input is involved.
- JDBC resources use try-with-resources; result sets in newer code paths are also closed explicitly.
- Unique constraints protect usernames, game IDs, transaction IDs, and library ownership.
- Authentication failures, missing games, duplicate purchases, invalid installation requests, and failed updates return clear console messages rather than terminating the program.
- Numeric menu input and game price input are read with retry loops in `GameLibraryManagement`.
- Unexpected SQLite errors during initialization are surfaced as `IllegalStateException` instead of being silently ignored.

## 7. Design decisions and trade-offs

| Decision | Reason | Trade-off |
|---|---|---|
| Plain JDBC instead of an ORM | Keeps the project focused on SQL and OOP fundamentals | More manual mapping between result sets and objects |
| SQLite local file database | No server setup; easy to run and demonstrate | Not designed for concurrent multi-user access |
| Service classes own SQL | Clear separation from console code and models | A repository/DAO layer would be cleaner for a larger application |
| Console UI | Keeps the focus on backend logic and OOP | No graphical interface or accessibility features |
| Simulated installation | Demonstrates file operations without distributing real games | Does not download or launch actual software |
| Plaintext demo passwords | Simple authentication demonstration for coursework | Not secure for real use |
| Cascading foreign keys | Deleting a user or game keeps related tables consistent | Installed files on disk are not removed by admin delete actions |

For production use, the next steps would be password hashing, a repository layer, a GUI or web interface, and a server-backed database. See the limitations section of the main [README](../README.md#limitations-and-notes).
