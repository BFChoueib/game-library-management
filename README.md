# Game Library Management System

A console-based game library application inspired by Steam, built in Java with object-oriented design, JDBC, and SQLite. Users can register, browse a catalog, purchase games, manage a personal library, and install or uninstall local game files. Administrators can manage the catalog and user accounts.

This project was originally developed as a university OOP project and has been packaged as a Maven application with automated tests and full documentation.

![Java 17](https://img.shields.io/badge/Java-17-orange)
![SQLite](https://img.shields.io/badge/Database-SQLite-003B57)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36)
![JUnit 5](https://img.shields.io/badge/Tests-JUnit%205-25A162)
![License: MIT](https://img.shields.io/badge/License-MIT-green)

## Table of contents

- [Overview](#overview)
- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture at a glance](#architecture-at-a-glance)
- [Project structure](#project-structure)
- [OOP principles demonstrated](#oop-principles-demonstrated)
- [Database design](#database-design)
- [Getting started](#getting-started)
- [Demo accounts](#demo-accounts)
- [Usage](#usage)
- [Simulated game installation](#simulated-game-installation)
- [Configuration](#configuration)
- [Testing](#testing)
- [Documentation](#documentation)
- [Limitations and notes](#limitations-and-notes)
- [Roadmap](#roadmap)
- [Author](#author)
- [License](#license)

## Overview

The application runs entirely in the terminal. On startup it initializes a local SQLite database, creates the required tables, and inserts a small demo catalog and two demo accounts if they do not already exist.

An administrator can add or remove games, inspect the catalog, view registered users, and delete user accounts. A regular user can browse the catalog, buy games, view their library and transaction history, update their email or password, and install or uninstall owned games.

The purchase and installation rules are enforced in the application: a user cannot buy the same game twice, cannot install a game they do not own, and cannot install the same game twice without uninstalling it first.

## Features

### User features

- Register a new account with a unique username, password, and email.
- Log in and log out.
- Browse the available game catalog with ID, title, genre, and price.
- Purchase a game; the purchase is added to the user's library and recorded as a transaction.
- Duplicate purchases are rejected.
- View the games in a personal library.
- Update the account email and optionally change the password.
- View account information, including how many owned games are currently installed.
- Download and install an owned game through a local, simulated installation flow.
- View installed games and their installation paths.
- Uninstall an installed game after confirmation; the local game folder is removed and the library state is updated.
- View personal transaction history with game ID, amount, and transaction date.

### Administrator features

- Log in to a separate administrator menu.
- Add a game with a unique game ID, title, genre, numeric price, and description.
- Delete a game by game ID.
- View all games in the catalog.
- View all registered users with their account type and email.
- Delete another user account; an administrator cannot delete their own account.
- Deleting a user or a game also removes related library and transaction rows through database cascading.

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 17 (built and tested with JDK 21 targeting Java 17) |
| Database | SQLite 3 via `sqlite-jdbc` 3.51.1.0 |
| Data access | JDBC with prepared statements |
| Build tool | Apache Maven |
| Testing | JUnit 5 (Jupiter) |
| User interface | Interactive console menus using `Scanner` |
| Collections | `ArrayList` |
| File handling | `java.nio.file` and `java.io` for simulated game installations |

## Architecture at a glance

```mermaid
flowchart LR
    CLI["GameLibraryManagement<br/>console menus and input"] --> AUTH["AuthService<br/>login and role checks"]
    CLI --> US["UserService<br/>accounts, library, transactions"]
    CLI --> GS["GameService<br/>catalog management"]
    CLI --> GFM["GameFileManager<br/>simulated installation"]
    AUTH --> US
    US --> DBM["DatabaseManager<br/>connections, schema, seed data"]
    GS --> DBM
    GFM --> DBM
    DBM --> DB[("SQLite<br/>game_library.db")]
    GFM --> FILES["Local folder<br/>game_installations/"]
```

The code is organized into four packages:

- `main`: console application entry point, menus, and input handling.
- `model`: domain classes (`User`, `Admin`, `Game`, `Library`, `Transaction`).
- `service`: business logic and data access (`AuthService`, `UserService`, `GameService`, `GameFileManager`).
- `database`: SQLite connection handling, schema creation, and demo data seeding.

For class diagrams, sequence flows, and design details, see [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Project structure

```text
game-library-management/
├── database/
│   ├── schema.sql                    # SQLite schema reference
│   └── seed.sql                      # Demo catalog, accounts, library, transactions
├── docs/
│   ├── ARCHITECTURE.md               # Packages, classes, OOP mapping, sequence flows
│   ├── DATABASE.md                   # ER diagram, tables, constraints, data lifecycle
│   ├── Game_Library_Management_Presentation.pptx  # Original project presentation
│   ├── PUBLICATION_NOTES.md          # Changes made when preparing this repository
│   ├── TESTING.md                    # Automated tests and manual test checklist
│   └── USER_GUIDE.md                 # Step-by-step menu walkthroughs
├── src/
│   ├── main/java/
│   │   ├── database/DatabaseManager.java
│   │   ├── main/GameLibraryManagement.java
│   │   ├── model/
│   │   │   ├── Admin.java
│   │   │   ├── Game.java
│   │   │   ├── Library.java
│   │   │   ├── Transaction.java
│   │   │   └── User.java
│   │   └── service/
│   │       ├── AuthService.java
│   │       ├── GameFileManager.java
│   │       ├── GameService.java
│   │       └── UserService.java
│   └── test/java/
│       ├── database/DatabaseManagerTest.java
│       └── service/GameLibraryServiceTest.java
├── .gitignore
├── LICENSE
├── pom.xml
└── README.md
```

## OOP principles demonstrated

- **Encapsulation:** model classes keep fields private and expose controlled access through getters and setters. Database and file operations are kept inside service and database classes rather than in the model classes.
- **Inheritance:** `Admin` extends `User` and adds an `adminId` field.
- **Polymorphism:** `AuthService.login` returns a `User`, which may be a regular `User` or an `Admin`; `AuthService.isAdmin` checks the runtime type. `Game` and `Transaction` override `toString()` to control how they are displayed.
- **Abstraction through services:** `UserService`, `GameService`, `AuthService`, and `GameFileManager` expose high-level operations while hiding JDBC queries and file operations from the console layer.
- **Composition:** `Library` contains a collection of `Game` objects; `Transaction` records the user, game, amount, and date of a purchase.
- **Separation of concerns:** the `main`, `model`, `service`, and `database` packages separate presentation, domain data, business logic, and persistence.

## Database design

The application uses four SQLite tables:

| Table | Purpose |
|---|---|
| `users` | Registered regular users and administrators |
| `games` | Game catalog with game ID, title, genre, price, and description |
| `libraries` | Games owned by each user, plus installation status and install path |
| `transactions` | Purchase history with transaction ID, user, game, amount, and timestamp |

Key rules:

- `users.username`, `games.game_id`, `transactions.transaction_id`, and the `(user_id, game_id)` pair in `libraries` are unique.
- Foreign keys are enabled on every connection with `PRAGMA foreign_keys = ON`.
- Deleting a user or game cascades to related `libraries` and `transactions` rows.
- The database is created automatically on first run as `game_library.db` in the working directory.

The complete ER diagram, column definitions, and sample data are in [`docs/DATABASE.md`](docs/DATABASE.md). SQL reference files are provided in [`database/schema.sql`](database/schema.sql) and [`database/seed.sql`](database/seed.sql).

## Getting started

### Prerequisites

- JDK 17 or newer
- Apache Maven 3.9 or newer
- An interactive terminal

Check your installation:

```bash
java -version
mvn -version
```

### Build and run

From the repository root:

```bash
mvn clean package
java -jar target/game-library-management-1.0.0.jar
```

`mvn clean package` runs the automated tests and builds a runnable JAR that includes the SQLite JDBC driver.

To skip tests while packaging:

```bash
mvn clean package -DskipTests
```

To run the tests only:

```bash
mvn test
```

### First run

When the application starts for the first time, it creates:

- `game_library.db` in the current working directory.
- `game_installations/` when a user installs a game for the first time.

For predictable file locations, start the application from the repository root. On later runs, the existing database is reused and the seed statements are ignored when the demo records already exist.

To reset the demo data, stop the application and delete `game_library.db` (and optionally `game_installations/`). They are excluded from Git by `.gitignore`.

## Demo accounts

The database seed creates these local demo accounts:

| Role | Username | Password | Notes |
|---|---|---|---|
| Administrator | `admin` | `admin123` | Can manage games and users |
| User | `john` | `password123` | Owns demo games `G002` (Counter Strike 2) and `G004` (Minecraft) |

The demo catalog contains five games:

| Game ID | Title | Genre | Price |
|---|---|---|---:|
| `G001` | The Witcher 3 | RPG | $29.99 |
| `G002` | Counter Strike 2 | FPS | $0.00 |
| `G003` | Stardew Valley | Simulation | $14.99 |
| `G004` | Minecraft | Sandbox | $26.95 |
| `G005` | Grand Theft Auto V | Action | $29.99 |

> These credentials and plaintext passwords are for local demonstration only. Do not reuse them in any real deployment.

## Usage

At the main menu, choose:

1. **Login** to enter as an administrator or regular user.
2. **Register** to create a new regular user account.
3. **Exit** to close the application.

Menus use numbers, and prompts expect the exact value (for example, game IDs such as `G001`) followed by Enter.

For detailed walkthroughs of every menu option, with example inputs, see [`docs/USER_GUIDE.md`](docs/USER_GUIDE.md).

## Simulated game installation

The install/download feature is a local simulation designed to demonstrate file handling and library state changes. It does **not** download real games or game binaries.

When a user installs an owned game, the application:

1. Creates `game_installations/<username>/<Game_Title>/`.
2. Writes a placeholder file named `<Game_Title>.exe` that contains plain text, not executable code.
3. Writes a `README.txt` with the game details and sample system requirements.
4. Writes a `config.ini` with sample graphics and audio settings.
5. Generates 1 to 5 `save_game_N.sav` files with placeholder save data.
6. Updates the matching `libraries` row with `is_installed = 1` and the installation path.

Uninstalling a game asks for confirmation, deletes that game's installation folder, and resets `is_installed = 0` and `install_path = NULL`. Because uninstall deletes files, use a directory where this is safe; the default location is `game_installations/` inside the working directory.

## Configuration

Two optional JVM system properties override the default storage locations:

| Property | Default | Purpose |
|---|---|---|
| `-Dgamelibrary.db=<path>` | `game_library.db` | SQLite database file path |
| `-Dgamelibrary.installations=<path>` | `game_installations` | Root folder for simulated game installations |

Example:

```bash
java -Dgamelibrary.db=data/demo.db -Dgamelibrary.installations=data/installations -jar target/game-library-management-1.0.0.jar
```

Create the parent directory first (`mkdir data`). Relative paths are resolved from the current working directory.

## Testing

Run the automated test suite with:

```bash
mvn test
```

The project currently has **10 JUnit 5 tests** across two test classes. They cover:

- Seeded row counts and idempotent database initialization.
- Foreign-key cascading when a user is deleted.
- Rejection of duplicate library ownership.
- User registration, login, and admin role detection.
- Adding and deleting a game.
- Duplicate purchase protection, library contents, and transaction storage.
- Unique transaction ID generation.
- Persistence of profile email and password changes.
- Install and uninstall file creation/removal and database state updates.

Tests use temporary SQLite files and a temporary installation folder, so they do not modify local application data. See [`docs/TESTING.md`](docs/TESTING.md) for test design, manual test cases, and edge cases.

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — architecture, package responsibilities, class diagram, OOP mapping, and sequence flows.
- [`docs/DATABASE.md`](docs/DATABASE.md) — ER diagram, table specifications, constraints, seed data, and database lifecycle.
- [`docs/USER_GUIDE.md`](docs/USER_GUIDE.md) — step-by-step guide to admin and user workflows.
- [`docs/TESTING.md`](docs/TESTING.md) — automated tests, manual checklist, and known gaps.
- [`docs/PUBLICATION_NOTES.md`](docs/PUBLICATION_NOTES.md) — what changed when the original archive was prepared for GitHub.
- [`docs/Game_Library_Management_Presentation.pptx`](docs/Game_Library_Management_Presentation.pptx) — original university presentation.

## Limitations and notes

- This is an educational console application, not a production storefront or launcher.
- Passwords are stored in plaintext in the local SQLite database. Authentication is simplified for coursework and should not be reused as-is in a real system.
- Game installation is simulated locally; no network download or real game execution takes place.
- The application is designed for one local user session at a time.
- Application data is stored in SQLite only; there is no server, REST API, or multi-user concurrency layer.
- Deleting a user or game removes related database rows through cascading, but existing folders under `game_installations/` for that user or game are not removed automatically by those admin actions.
- The application is not affiliated with Steam or any game publisher. Game titles in the demo catalog are used only as sample data.

## Roadmap

The original project presentation listed these ideas for future work. None are implemented yet:

- Graphical user interface with JavaFX.
- Online multiplayer support.
- Cloud save functionality.
- Game reviews and ratings.

## Author

**Choueib Ben Fraj**

- GitHub: [github.com/BFChoueib](https://github.com/BFChoueib)
- LinkedIn: [linkedin.com/in/choueib-ben-fraj](https://www.linkedin.com/in/choueib-ben-fraj/)

## License

This project is licensed under the MIT License. See [`LICENSE`](LICENSE).
