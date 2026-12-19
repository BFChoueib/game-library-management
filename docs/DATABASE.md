# Database documentation

The application uses a local SQLite database accessed through JDBC. The database file and schema are created automatically on first start.

## 1. Storage and lifecycle

- **Default file:** `game_library.db` in the current working directory.
- **Override:** pass `-Dgamelibrary.db=<path>` when starting the application.
- **Schema creation:** `DatabaseManager.initializeDatabase()` creates four tables with `CREATE TABLE IF NOT EXISTS`.
- **Seed data:** the same method inserts demo users, games, library entries, and transactions with `INSERT OR IGNORE`.
- **Foreign keys:** `PRAGMA foreign_keys = ON` is executed on every connection because SQLite disables foreign-key enforcement by default per connection.
- **Reference SQL:** [`database/schema.sql`](../database/schema.sql) and [`database/seed.sql`](../database/seed.sql).

The schema is designed for a fresh database created by this version of the application. If you reuse a database file created by an older version of the project, delete it and let the application recreate the tables.

To reset the local demo:

1. Stop the application.
2. Delete `game_library.db` (and any `game_library.db-journal`, `-wal`, or `-shm` files if present).
3. Optionally delete `game_installations/` to remove simulated installed games.
4. Start the application again.

## 2. Entity-relationship diagram

```mermaid
erDiagram
    USERS ||--o{ LIBRARIES : owns
    USERS ||--o{ TRANSACTIONS : makes
    GAMES ||--o{ LIBRARIES : "is owned in"
    GAMES ||--o{ TRANSACTIONS : "is purchased in"

    USERS {
        INTEGER id PK
        VARCHAR username UK
        VARCHAR password
        VARCHAR email
        VARCHAR user_type
    }

    GAMES {
        INTEGER id PK
        VARCHAR game_id UK
        VARCHAR title
        VARCHAR genre
        DECIMAL price
        TEXT description
    }

    LIBRARIES {
        INTEGER id PK
        INTEGER user_id FK
        VARCHAR game_id FK
        DATETIME purchase_date
        BOOLEAN is_installed
        VARCHAR install_path
    }

    TRANSACTIONS {
        INTEGER id PK
        VARCHAR transaction_id UK
        INTEGER user_id FK
        VARCHAR game_id FK
        DECIMAL amount
        DATETIME transaction_date
    }
```

Relationship summary:

- One user can own zero or more library entries.
- One game can appear in zero or more users' libraries.
- A library entry belongs to exactly one user and references exactly one game.
- Each user and each game can be referenced by zero or more transactions.
- A user can own a given game at most once because `(user_id, game_id)` is unique in `libraries`.

## 3. Table specifications

### `users`

Stores regular users and administrators.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `INTEGER` | Primary key, auto-increment | Internal numeric identifier used by foreign keys |
| `username` | `VARCHAR(50)` | Unique, not null | Login name entered by the user |
| `password` | `VARCHAR(100)` | Not null | Plaintext demo password; not for production use |
| `email` | `VARCHAR(100)` | Not null | Displayed to the user and to administrators |
| `user_type` | `VARCHAR(10)` | Default `'USER'` | `USER` or `ADMIN`; the application treats `ADMIN` as an administrator |

### `games`

Stores the game catalog.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `INTEGER` | Primary key, auto-increment | Internal row identifier |
| `game_id` | `VARCHAR(10)` | Unique, not null | Public game code used in menus, for example `G001` |
| `title` | `VARCHAR(100)` | Not null | Displayed title and basis for the simulated install folder name |
| `genre` | `VARCHAR(50)` | Not null | Free-text genre such as `RPG` or `FPS` |
| `price` | `DECIMAL(10,2)` | Not null | Stored through a Java `double`; displayed with two decimals and a dollar sign |
| `description` | `TEXT` | Nullable | Optional description |

### `libraries`

Connects users to the games they own and tracks installation state.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `INTEGER` | Primary key, auto-increment | Internal row identifier |
| `user_id` | `INTEGER` | Not null, foreign key to `users(id)` on delete cascade | Owner of the library entry |
| `game_id` | `VARCHAR(10)` | Not null, foreign key to `games(game_id)` on delete cascade | Owned game |
| `purchase_date` | `DATETIME` | Default `CURRENT_TIMESTAMP` | Set automatically when the game is added to the library |
| `is_installed` | `BOOLEAN` | Default `0` | SQLite stores `0` for not installed and `1` for installed |
| `install_path` | `VARCHAR(255)` | Nullable | Path to the simulated game folder while installed; `NULL` after uninstall |

Additional constraint:

- `UNIQUE (user_id, game_id)` prevents the same user from owning the same game twice, even if two insert requests are attempted.

### `transactions`

Stores purchase history.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `INTEGER` | Primary key, auto-increment | Internal row identifier |
| `transaction_id` | `VARCHAR(20)` | Unique, not null | Generated as `T` plus 12 uppercase hexadecimal characters (13 characters total) |
| `user_id` | `INTEGER` | Not null, foreign key to `users(id)` on delete cascade | Buyer |
| `game_id` | `VARCHAR(10)` | Not null, foreign key to `games(game_id)` on delete cascade | Purchased game |
| `amount` | `DECIMAL(10,2)` | Not null | Price recorded at purchase time |
| `transaction_date` | `DATETIME` | Default `CURRENT_TIMESTAMP` | SQLite stores this value in UTC; the application reads it as UTC and formats it in local time |

## 4. Seed data

The application inserts the following records on every startup with `INSERT OR IGNORE`. Existing rows are kept, so repeated startups do not create duplicates.

### Demo accounts

| Username | Password | Email | `user_type` |
|---|---|---|---|
| `admin` | `admin123` | `admin@gamelibrary.com` | `ADMIN` |
| `john` | `password123` | `john@email.com` | `USER` |

### Demo catalog

| `game_id` | Title | Genre | Price | Description |
|---|---|---|---:|---|
| `G001` | The Witcher 3 | RPG | 29.99 | Open world RPG adventure |
| `G002` | Counter Strike 2 | FPS | 0.00 | Competitive shooter |
| `G003` | Stardew Valley | Simulation | 14.99 | Farming simulator |
| `G004` | Minecraft | Sandbox | 26.95 | Creative building game |
| `G005` | Grand Theft Auto V | Action | 29.99 | Open world action |

### Demo library and transactions for `john`

| Game | `is_installed` after seed | `install_path` after seed | Transaction ID | Amount |
|---|---|---|---|---|
| `G002` Counter Strike 2 | `0` | `NULL` | `T001` | 0.00 |
| `G004` Minecraft | `0` | `NULL` | `T002` | 26.95 |

A freshly seeded database does not mark any game as installed. A game becomes installed only after `john` or another owner completes the install flow.

## 5. Data integrity rules

| Rule | Enforcement |
|---|---|
| Usernames are unique | `users.username UNIQUE` and `UserService.userExists` before registration |
| Game IDs are unique | `games.game_id UNIQUE` and `GameService.gameExists` before adding a game |
| A user owns a game at most once | Console check in `purchaseGame` and `libraries UNIQUE (user_id, game_id)` |
| Re-adding a seeded game does not duplicate ownership | `INSERT OR IGNORE` in seed and `addGameToLibrary` |
| Transaction IDs are unique and fit the column | `Transaction.generateId()` and `transactions.transaction_id UNIQUE` |
| Deleting a user removes their library and transactions | `ON DELETE CASCADE` with foreign keys enabled |
| Deleting a game removes related library and transaction rows | `ON DELETE CASCADE` with foreign keys enabled |
| Installation state matches the local folder | `GameFileManager` creates or deletes the folder and updates `libraries` in the same operation |

### Notes on timestamps

- `purchase_date` and `transaction_date` use SQLite's `CURRENT_TIMESTAMP`, which is UTC.
- When transaction history is loaded, `UserService` uses a UTC `Calendar` to read `transaction_date`, then `Transaction.toString()` formats it in the local time zone. This keeps the purchase confirmation and the later history view aligned.
- `purchase_date` is stored for reference but is not displayed in the current console menus.

### Notes on cascading deletes and local files

- Database cascading only affects rows in SQLite.
- If an administrator deletes a user or a game, existing folders under `game_installations/` are left on disk.
- Uninstalling from the user menu removes only the selected game's folder and updates that user's library entry.

## 6. Manual setup and inspection

The application does not require manual SQL setup. The SQL files are provided for reference, assignments, or manual inspection.

Manual setup with a SQLite CLI:

```bash
sqlite3 game_library.db < database/schema.sql
sqlite3 game_library.db < database/seed.sql
```

Useful inspection queries:

```sql
-- Tables in the database
SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name;

-- Catalog
SELECT game_id, title, genre, price FROM games ORDER BY game_id;

-- Library with installation state
SELECT u.username, g.title, l.is_installed, l.install_path
FROM libraries l
JOIN users u ON u.id = l.user_id
JOIN games g ON g.game_id = l.game_id
ORDER BY u.username, g.title;

-- Transaction history
SELECT t.transaction_id, u.username, t.game_id, t.amount, t.transaction_date
FROM transactions t
JOIN users u ON u.id = t.user_id
ORDER BY t.transaction_date DESC;
```

You can also open `game_library.db` with a GUI tool such as DB Browser for SQLite.
