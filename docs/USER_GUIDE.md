# User guide

This guide walks through the console menus of the Game Library Management System.

## 1. Start the application

From the repository root:

```bash
mvn clean package
java -jar target/game-library-management-1.0.0.jar
```

You should see output similar to:

```text
Initializing database...
Database initialized successfully!
==========================================
    GAME LIBRARY MANAGEMENT SYSTEM
    (Database Version)
==========================================

=== MAIN MENU ===
1. Login
2. Register
3. Exit
Choose an option:
```

The application uses the current working directory for runtime files:

- `game_library.db` — SQLite database.
- `game_installations/` — simulated installed games, created after the first install.

Menus are navigated by typing a number and pressing Enter after each prompt. Usernames and game IDs are case-sensitive in the database queries, so enter them exactly as listed.

## 2. Main menu

| Option | Action |
|---:|---|
| `1` | Log in with an existing account |
| `2` | Register a new regular user account |
| `3` | Exit the application |

### Register a new account

Choose `2` from the main menu.

```text
Enter username: sara
Enter password: sara123
Enter email: sara@example.com
User 'sara' added to database!
Registration successful! You can now login.
```

- The username must not already exist; otherwise the application prints `Username already exists!` and returns to the main menu.
- New accounts are created as regular users (`USER`), never as administrators.
- The current version does not enforce password strength or email format; use realistic values if you extend the project.

### Log in

Choose `1` from the main menu and enter your username and password.

- Valid administrator credentials open the **Admin Menu**.
- Valid regular user credentials open the **User Menu**.
- Invalid credentials print `Invalid username or password!` and return to the main menu.

With the seeded demo accounts:

| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `admin123` |
| User | `john` | `password123` |

## 3. Administrator menu

After logging in as `admin`, the following menu is displayed:

```text
=== ADMIN MENU ===
1. Add Game
2. Delete Game
3. View All Games
4. View All Users
5. Delete User
6. Logout
Choose an option:
```

### 3.1 Add a game

Choose `1` and provide:

1. **Game ID** — must be unique, for example `G006`.
2. **Title** — for example `Hades`.
3. **Genre** — for example `Action`.
4. **Price** — a numeric value, for example `24.99`.
5. **Description** — free text.

Example:

```text
Enter Game ID: G006
Enter Game Title: Hades
Enter Genre: Action
Enter Price: 24.99
Enter Description: Roguelike dungeon crawler
Game 'Hades' added to database!
```

- If the game ID already exists, the application prints `Game ID already exists!` and does not insert it.
- If the price is not numeric, the prompt repeats until a valid number is entered.
- A price of `0` is allowed, as with the demo game `G002`.

### 3.2 Delete a game

Choose `2`.

1. The catalog is displayed, sorted alphabetically by title.
2. Enter the game ID to delete.
3. The application deletes the game immediately; there is no extra confirmation prompt.

```text
Enter Game ID to delete: G006
Game with ID 'G006' deleted from database!
```

If the ID does not exist, the message is:

```text
Game with ID 'G006' not found!
```

Deleting a game also removes related rows from `libraries` and `transactions` through database cascading. Existing local game folders under `game_installations/` are not removed by this action.

### 3.3 View all games

Choose `3` to display the catalog sorted alphabetically by title:

```text
=== Available Games ===
1. ID: G002     | Title: Counter Strike 2     | Genre: FPS          | Price: $0.00
2. ID: G005     | Title: Grand Theft Auto V   | Genre: Action       | Price: $29.99
3. ID: G004     | Title: Minecraft            | Genre: Sandbox      | Price: $26.95
4. ID: G003     | Title: Stardew Valley       | Genre: Simulation   | Price: $14.99
5. ID: G001     | Title: The Witcher 3        | Genre: RPG          | Price: $29.99
```

### 3.4 View all users

Choose `4` to display every account sorted by username:

```text
=== Registered Users ===
1. admin (Admin) - admin@gamelibrary.com
2. john (User) - john@email.com
```

### 3.5 Delete a user

Choose `5`.

1. The user list is displayed.
2. Enter the username to delete.
3. The account is deleted immediately; there is no extra confirmation prompt.
4. You cannot delete the account you are currently logged in with.

```text
Enter username to delete: john
User 'john' deleted from database!
```

Deleting a user cascades to that user's `libraries` and `transactions` rows. Existing local folders under `game_installations/<username>/` are not removed by this action.

### 3.6 Logout

Choose `6` to return to the main menu.

## 4. User menu

After logging in as a regular user such as `john`, the following menu is displayed:

```text
=== USER MENU ===
1. View All Games
2. View My Library
3. Purchase Game
4. Download & Install Game
5. Uninstall Game
6. View Installed Games
7. View My Information
8. Modify My Information
9. View My Transactions
10. Logout
Choose an option:
```

### 4.1 Browse the catalog

Choose `1` to display all games with ID, title, genre, and price. The catalog is sorted alphabetically by title.

### 4.2 View my library

Choose `2` to display the games owned by the current user.

The seeded user `john` owns two games:

- `G002` — Counter Strike 2
- `G004` — Minecraft

A user who has not purchased anything sees:

```text
Your library is empty. Purchase some games!
```

### 4.3 Purchase a game

Choose `3`.

1. The catalog is displayed.
2. Enter the ID of the game to purchase.

Example:

```text
Enter Game ID to purchase: G003
Game purchased successfully!
Transaction: Transaction ID: T7A3F9C2B1D4E | User: john | Game ID: G003 | Amount: $14.99 | Date: 2026-12-19 20:50:12
```

Rules:

- The game ID must exist in the catalog.
- A user cannot purchase the same game twice. The message is `You already own this game!`.
- A successful purchase adds the game to the user's library and records a transaction with a generated ID and the game price.
- The transaction ID format is `T` followed by 12 uppercase hexadecimal characters.

### 4.4 Download and install a game

Choose `4`.

1. The user's library is displayed.
2. Enter the ID of an owned game.
3. Confirm with `y` when prompted.

Example:

```text
Enter Game ID to download and install: G003
Download Stardew Valley? (y/n): y
Downloading Stardew Valley...
Creating game files...
  Created 6 game files
[OK] Game 'Stardew Valley' installed successfully!
  Location: game_installations/john/Stardew_Valley/
```

Possible outcomes:

| Situation | Message |
|---|---|
| Library is empty | `Your library is empty. Purchase games first!` |
| Game is not owned | `You don't own this game! Purchase it first.` |
| Game is already installed | `Game is already installed!` followed by the install path |
| User answers anything other than `y` | `Download cancelled.` |

The installation is simulated and only creates local placeholder files. It does not download a real game. See [Simulated game installation](#6-simulated-game-installation).

### 4.5 Uninstall a game

Choose `5`.

1. Installed games are listed.
2. Enter the ID of the installed game.
3. Confirm with `y`.

Example:

```text
Uninstall Stardew Valley? This will delete game files. (y/n): y
Uninstalling Stardew Valley...
[OK] Game uninstalled successfully!
```

- If the game is not installed, the application prints `Game is not installed!`.
- Confirming deletes the local game folder and resets the library entry to not installed.
- Cancelling prints `Uninstall cancelled.` and leaves files and database state unchanged.

### 4.6 View installed games

Choose `6` to list installed games and their paths. If none are installed:

```text
No games installed. Download some games!
```

### 4.7 View my information

Choose `7` to show the current username, email, number of owned games, and installation count.

```text
=== My Information ===
Username: john
Email: john@email.com
Games in Library: 2
Games Installed: 0 / 2
```

### 4.8 Modify my information

Choose `8` to update the account email and optionally set a new password.

```text
Current email: john@email.com
Enter new email: john.new@example.com
Do you want to change password? (y/n): y
Enter new password: newpass456
Profile updated successfully!
```

- Answer `n` to the password question to keep the current password.
- The changes are saved to the SQLite database and take effect on the next login.
- The current version does not validate email format or password strength.

### 4.9 View my transactions

Choose `9` to display the user's transactions, newest first.

```text
=== My Transactions ===
Transaction ID: T7A3F9C2B1D4E | User: john | Game ID: G003 | Amount: $14.99 | Date: 2026-12-19 20:50:12
```

If there are no transactions:

```text
No transactions found.
```

### 4.10 Logout

Choose `10` to return to the main menu.

## 5. Complete sample walkthrough

A short end-to-end flow to try after starting the application:

1. Log in as `admin` / `admin123`.
2. Choose `3` to confirm that five demo games are visible.
3. Choose `6` to log out.
4. Choose `1` and log in as `john` / `password123`.
5. Choose `3`, enter `G003`, and confirm that the purchase succeeds.
6. Choose `3` again, enter `G003`, and confirm that `You already own this game!` is printed.
7. Choose `4`, enter `G003`, answer `y`, and note the installation path.
8. Choose `6` to see Stardew Valley in the installed list.
9. Choose `7` to see one installed game in the account summary.
10. Choose `8` to change the email or password, then log out and log back in with the new values.
11. Choose `5`, enter `G003`, answer `y`, and confirm that the uninstall succeeds.
12. Choose `6` again to confirm that no games are installed.

## 6. Simulated game installation

The project demonstrates the workflow of installing and uninstalling a game without downloading copyrighted game content.

For a game titled `Stardew Valley` and a user named `john`, the application creates:

```text
game_installations/
└── john/
    └── Stardew_Valley/
        ├── Stardew_Valley.exe
        ├── README.txt
        ├── config.ini
        ├── save_game_1.sav
        ├── save_game_2.sav
        └── ... (one to five save files in total)
```

| File | Content |
|---|---|
| `<Game_Title>.exe` | Plain-text placeholder with the game title and version text; not a real executable |
| `README.txt` | Game details and sample system requirements |
| `config.ini` | Sample graphics and audio settings |
| `save_game_N.sav` | Placeholder save files with a random playtime value and save timestamp |

Uninstall deletes the game folder for that user and marks the library entry as not installed.

## 7. Resetting the demo

Stop the application, then delete `game_library.db` to restore the initial demo accounts, catalog, library, and transactions. Delete `game_installations/` as well if you want to remove simulated installations.

On Windows PowerShell:

```powershell
Remove-Item -LiteralPath .\game_library.db -ErrorAction SilentlyContinue
Remove-Item -LiteralPath .\game_installations -Recurse -Force -ErrorAction SilentlyContinue
```

On macOS or Linux:

```bash
rm -f game_library.db
rm -rf game_installations
```

Both paths are ignored by Git.
